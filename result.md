# 住宿分配系统代码分析报告

## 一、"未分配学生"与"待分配学生队列"状态源分析

### 1.1 住宿分配页的"未分配学生"

**代码驱动：**
- 前端API：`getAllocationStudentPage()` -> `/allocation/students/page`
- 后端控制器：`AllocationController.studentPage()`
- 后端服务：`AllocationServiceImpl.studentPage()`
- Mapper查询：`studentMapper.selectStudentPage()` (StudentMapper.xml:5-46)

**数据状态驱动：**
```sql
-- 核心查询逻辑（无 bed_id 过滤条件）
SELECT s.*, ...
FROM student s
LEFT JOIN department d ON s.department_id = d.id AND d.deleted = 0
-- ... 其他关联表
WHERE s.deleted = 0
-- 可选过滤条件：campusId, departmentId, majorId, grade, classId, gender, name, studentNo
ORDER BY s.student_no
```

**关键特征：**
- 直接从 `student` 表查询，**不关联** `pending_student` 表
- 查询结果包含**所有学生**（已分配 + 未分配）
- 前端通过 `bedInfo` 字段判断：`bedInfo == null` 显示"未分配"
- 数据状态由 `student.bed_id` 字段驱动：`bed_id IS NULL` = 未分配

---

### 1.2 待分配学生队列

**代码驱动：**
- 前端API：`getPendingStudentPage()` -> `/pending-student/page`
- 后端控制器：`PendingStudentController.page()`
- 后端服务：`PendingStudentServiceImpl.page()`
- Mapper查询：`studentMapper.selectPendingStudentPage()` (StudentMapper.xml:96-134)

**数据状态驱动：**
```sql
-- 核心查询逻辑（INNER JOIN pending_student）
SELECT s.*, ...
FROM student s
INNER JOIN pending_student ps ON s.id = ps.student_id AND ps.deleted = 0
-- ... 其他关联表
WHERE s.deleted = 0
-- 可选过滤条件
ORDER BY s.student_no
```

**关键特征：**
- 通过 `pending_student` 关联表查询，使用 **INNER JOIN**
- 仅显示在 `pending_student` 表中存在记录的学生
- 数据状态由 `pending_student` 表记录驱动：存在记录 = 在队列中

---

### 1.3 结论：不是同一套状态源

| 维度 | 住宿分配页的未分配学生 | 待分配学生队列 |
|------|----------------------|----------------|
| **数据源** | `student` 表 | `pending_student` 关联表 |
| **查询方式** | LEFT JOIN，无过滤 | INNER JOIN，强制关联 |
| **状态驱动** | `student.bed_id IS NULL` | `pending_student` 表存在记录 |
| **包含范围** | 所有学生（含已分配） | 仅队列中的学生 |
| **显示逻辑** | 前端判断 `bedInfo == null` | 后端已过滤 |

**重要区别：**
- 学生A：`bed_id IS NULL` 但不在 `pending_student` 中 → 住宿分配页显示"未分配"，但不在待分配队列中
- 学生B：在 `pending_student` 中但 `bed_id IS NOT NULL` → 一键分配时会被跳过（AllocationServiceImpl.java:156）

---

## 二、一键分配完整调用链分析

### 2.1 调用链路图

```
前端 (index.vue:557-578)
    ↓ handleAutoAssign()
    ↓ 确认弹窗
    ↓ autoAssign(queryParams.campusId)
API (allocation.js:21-23)
    ↓ POST /allocation/auto-assign?campusId=xxx
后端控制器 (AllocationController.java)
    ↓ @PostMapping("/auto-assign")
后端服务 (AllocationServiceImpl.java:144-192)
    ↓ @Transactional(rollbackFor = Exception.class)
    ↓ autoAssign(Long campusId)
```

---

### 2.2 系统最终处理哪些学生？

**代码位置：** AllocationServiceImpl.java:147-158

```java
// 步骤1：查询 ALL 待分配学生（无校区过滤）
List<PendingStudent> pendingList = pendingStudentMapper.selectList(
        new LambdaQueryWrapper<PendingStudent>());

// 步骤2：遍历每个待分配学生
for (PendingStudent pending : pendingList) {
    Student student = studentMapper.selectById(pending.getStudentId());
    // 跳过条件：学生不存在 或 已分配床位
    if (student == null || student.getBedId() != null) {
        continue;
    }
    // ... 分配逻辑
}
```

**最终处理的学生集合：**
> ✅ **必须同时满足：**
> 1. 在 `pending_student` 表中有记录（未被逻辑删除）
> 2. `student.bed_id IS NULL`（实际未分配床位）
>
> ❌ **注意：传入的 campusId 参数 NOT USED 用于过滤学生！**
> campusId 仅用于筛选房间，不用于筛选学生！

---

### 2.3 如何筛房？

**代码位置：** AllocationServiceImpl.java:160-185

```java
// 步骤1：根据学生性别确定房间类型
Integer roomType = (student.getGender() != null && student.getGender() == 2) ? 2 : 1;
// roomType = 1: 男寝, roomType = 2: 女寝

// 步骤2：查询该校区该类型的可用房间
List<Room> availableRooms = roomMapper.selectAvailableRooms(campusId, roomType);

// 步骤3：按房间顺序查找第一个有空床位的房间
for (Room room : availableRooms) {
    List<Bed> beds = bedMapper.selectList(
            new LambdaQueryWrapper<Bed>()
                    .eq(Bed::getRoomId, room.getId())
                    .eq(Bed::getStatus, 0));  // status=0: 空闲, status=1: 占用
    if (!beds.isEmpty()) {
        Bed bed = beds.get(0);  // 取第一个床位
        // ... 分配该床位
        break;
    }
}
```

**筛房策略：**
1. **性别匹配**：男→男寝(1)，女→女寝(2)，性别null默认男寝
2. **校区匹配**：使用传入的 `campusId` 查询该校区房间
3. **顺序优先**：按 `roomMapper.selectAvailableRooms` 返回顺序取第一个可用房间
4. **床位优先**：按数据库默认返回顺序取房间内第一个空闲床位（通常为床位插入顺序/ID升序，但无显式排序保证）

---

### 2.4 会修改哪些字段？

**代码位置：** AllocationServiceImpl.java:170-178

| 表名 | 字段名 | 修改前 | 修改后 | 说明 |
|------|--------|--------|--------|------|
| `bed` | `status` | 0 (空闲) | 1 (占用) | 标记床位已被占用 |
| `student` | `bed_id` | NULL | bed.getId() | 关联学生与床位 |
| `student` | `campus_id` | 原值 | campusId (入参) | **强制更新学生校区** |

**关键代码：**
```java
bed.setStatus(1);
bedMapper.updateById(bed);

student.setBedId(bed.getId());
if (campusId != null) {
    student.setCampusId(campusId);  // 强制覆盖学生原有校区！
}
studentMapper.updateById(student);
```

---

### 2.5 会删除哪些记录？

**代码位置：** AllocationServiceImpl.java:180

```java
pendingStudentMapper.deleteById(pending.getId());
```

**删除逻辑：**
- 从 `pending_student` 表中删除该学生的待分配记录
- 使用 MyBatis-Plus 的 `@TableLogic` 逻辑删除（`deleted` 字段置1）
- 分配成功的学生才会被删除，分配失败的保留在队列中

---

## 三、链路中最容易被忽略的隐含风险点

### 风险点1：校区参数不筛选学生，只筛选房间 ⚠️

**代码位置：** AllocationServiceImpl.java:147-148, 175-177

```java
// ❌ 查询待分配学生时，没有按 campusId 过滤！
List<PendingStudent> pendingList = pendingStudentMapper.selectList(
        new LambdaQueryWrapper<PendingStudent>());  // 无条件查询全部！

// ...

// ✅ 但会强制更新学生的 campusId
if (campusId != null) {
    student.setCampusId(campusId);  // 学生原校区被覆盖！
}
```

**风险场景：**
- 东校区待分配队列有学生A，西校区待分配队列有学生B
- 管理员在东校区页面点击"一键分配"
- **结果：学生B（西校区）也会被分配到东校区的床位，且 campusId 被强制改为东校区！**

**影响：** 跨校区学生被错误分配，数据一致性被破坏

---

### 风险点2：待分配队列与实际未分配学生不同步 ⚠️

**代码位置：** AllocationServiceImpl.java:156

```java
// 仅跳过已分配床位的学生，但不清理队列
if (student == null || student.getBedId() != null) {
    continue;  // 静默跳过，队列中残留脏数据！
}
```

**风险场景：**
- 学生A被手工分配床位，但未从待分配队列移除
- 点击一键分配时，学生A被静默跳过，但仍保留在待分配队列中
- 统计待分配人数时，学生A仍被计入总数（getRoomMatchStats 也会统计）

**影响：** 待分配统计人数不准，队列中存在大量"僵尸"记录

---

### 风险点3：无并发控制，可能超售 ⚠️

**代码位置：** AllocationServiceImpl.java:165-172

```java
// 查询空闲床位
List<Bed> beds = bedMapper.selectList(
        new LambdaQueryWrapper<Bed>()
                .eq(Bed::getRoomId, room.getId())
                .eq(Bed::getStatus, 0));

// 直接更新状态（无版本号、无乐观锁）
bed.setStatus(1);
bedMapper.updateById(bed);
```

**风险场景：**
- 两个并发请求同时查询到同一个空闲床位
- 两个请求都将床位状态设为1
- **结果：床位被分配给两个学生！**

**影响：** 床位冲突，数据不一致

---

### 风险点4：分配失败无重试，仅打日志 ⚠️

**代码位置：** AllocationServiceImpl.java:186-188

```java
if (!assigned) {
    log.warn("学生 {} 无可用床位", student.getStudentNo());
    // 仅打日志，学生仍留在待分配队列
}
```

**风险场景：**
- 一键分配时部分学生因无床位分配失败
- 这些学生仍留在待分配队列中
- 下次一键分配时会再次尝试（可能仍失败）

**影响：** 重复尝试浪费资源，管理员无法直观看到分配失败的学生

---

### 风险点5：性别为空默认分配男寝 ⚠️

**代码位置：** AllocationServiceImpl.java:160

```java
Integer roomType = (student.getGender() != null && student.getGender() == 2) ? 2 : 1;
// gender == null 或 gender != 2 → roomType = 1 (男寝)
```

**风险场景：**
- 女生性别未填写或为null
- 被默认分配到男寝！

**影响：** 严重的业务逻辑错误，可能导致管理事故

---

## 四、总结

### 核心数据流向

```
student 表 (bed_id 驱动未分配状态)
    ↓ 独立
pending_student 表 (记录驱动队列状态)
    ↓ 一键分配仅处理此表
    ↓ 按性别+校区筛选房间
    ↓ 更新 bed.status, student.bed_id/campus_id
    ↓ 删除 pending_student 记录
```

### 关键建议

1. **紧急修复**：一键分配时按 campusId 过滤待分配学生
2. **数据同步**：分配成功/失败后及时清理待分配队列脏数据
3. **并发控制**：床位分配添加乐观锁或数据库行级锁
4. **性别校验**：性别为空时抛出异常而非默认男寝
5. **结果反馈**：一键分配返回详细的成功/失败列表
