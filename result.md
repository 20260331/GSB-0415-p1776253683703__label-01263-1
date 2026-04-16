# 住宿分配系统代码深度分析报告

## 一、"未分配学生"与"待分配学生队列"状态源分析

### 1.1 住宿分配页的"未分配学生"

**代码驱动：**
- 前端：`frontend-admin/src/views/allocation/index.vue:521-532`
  - 调用API：`getAllocationStudentPage(queryParams)`
  - 显示条件：学生列表中 `bedInfo` 为 `null` 的学生

- 后端Controller：`backend/src/main/java/com/dormitory/controller/AllocationController.java`
  - 接口路径：`GET /api/allocation/student/page`

- 后端Service：`backend/src/main/java/com/dormitory/service/impl/AllocationServiceImpl.java:39-46`
  ```java
  public PageResult<Student> studentPage(...) {
      IPage<Student> page = studentMapper.selectStudentPage(pageParam, campusId, ...);
  }
  ```

- Mapper SQL：`backend/src/main/resources/mapper/StudentMapper.xml:5-46`
  ```sql
  SELECT s.*, ...
  FROM student s
  LEFT JOIN department d ON ...
  WHERE s.deleted = 0
    -- ❗注意：这里没有 bed_id IS NULL 过滤条件！
    <if test="campusId != null">
      AND s.campus_id = #{campusId}
    </if>
  ORDER BY s.student_no
  ```

**数据状态驱动：**
- 表：`student` 表
- 关键字段：无 `bed_id` 过滤，返回**所有学生**（包括已分配和未分配的）
- 前端显示：通过 `bed_info` 字段判断，为 NULL 时显示"未分配"
- 附加过滤：`deleted = 0`

---

### 1.2 "待分配学生队列"

**代码驱动：**
- 前端：`frontend-admin/src/views/allocation/pending.vue`
  - 调用API：`getPendingStudentPage(queryParams)`

- 后端Controller：`backend/src/main/java/com/dormitory/controller/PendingStudentController.java`

- Mapper SQL：`backend/src/main/resources/mapper/StudentMapper.xml:96-134`
  ```sql
  SELECT s.*, ...
  FROM student s
  INNER JOIN pending_student ps ON s.id = ps.student_id AND ps.deleted = 0  -- 关键：内连接队列表
  LEFT JOIN campus c ON ...
  WHERE s.deleted = 0
    <if test="campusId != null">
      AND s.campus_id = #{campusId}
    </if>
  ORDER BY s.student_no
  ```

**数据状态驱动：**
- 表：`pending_student` 关联表 + `student` 主表
- 关键关联：`pending_student.student_id = student.id`
- 附加过滤：`pending_student.deleted = 0` AND `student.deleted = 0`

---

### 1.3 结论：不是同一套状态源

| 维度 | 住宿分配页学生列表 | 待分配学生队列 |
|------|------------------|---------------|
| **数据来源表** | `student` 单表 | `student` + `pending_student` 双表关联 |
| **判断条件** | 无条件（所有学生），前端通过 `bed_info` 显示是否分配 | `EXISTS (SELECT 1 FROM pending_student WHERE student_id = student.id)` |
| **SQL连接方式** | 无连接（单表查询） | `INNER JOIN`（必须存在队列记录） |
| **bed_id过滤** | ❌ 无过滤（返回已分配和未分配学生） | ❌ 无过滤（队列中可能包含已分配床位的学生） |
| **同步机制** | 自动同步（分配后设置bed_id） | 手动操作（需点击"导入全部"等按钮），分配后仅`assign()`方法自动移除 |
| **包含关系** | 所有在校学生 | 队列中选中的学生（可能包含已分配床位的脏数据） |

**重要说明：**
- 学生未分配床位 → 一定在住宿分配页的学生列表中（因为查询所有学生）
- 学生未分配床位 → **不一定**在"待分配学生队列"中
- ❗ **学生在队列中 → 床位不一定未分配**
  - 导入队列时确实检查了 `bed_id IS NULL`
  - 但导入后学生被手动分配床位时，只有通过 `assign()` 方法分配才会自动从队列删除
  - 通过其他途径（如直接修改数据库、调宿、退宿等）分配床位后，队列记录不会自动移除
  - 队列查询 `selectPendingStudentPage` 没有 `bed_id IS NULL` 过滤条件
  - 一键分配时虽然会跳过 `bed_id != null` 的学生（第156行），但这只是分配时的检查，不影响队列数据本身
  - **结论：队列可能存在脏数据，需要定期清理**

---

## 二、"一键分配"完整调用链分析

### 2.1 调用链路总览

```
前端点击"一键分配"按钮
    ↓
frontend-admin/src/views/allocation/index.vue:557-578
handleAutoAssign()
    ↓
调用API: autoAssign(queryParams.campusId)
    ↓
backend/src/main/java/com/dormitory/controller/AllocationController.java
POST /api/allocation/auto-assign?campusId=xxx
    ↓
backend/src/main/java/com/dormitory/service/impl/AllocationServiceImpl.java:144-192
autoAssign(Long campusId) 【核心业务逻辑】
    ↓
事务提交 / 回滚
```

---

### 2.2 系统最终会处理哪些学生？

**代码位置：** `AllocationServiceImpl.java:147-158`

```java
public void autoAssign(Long campusId) {
    // 1. 查询所有待分配学生（注意：这里没有按校区过滤！）
    List<PendingStudent> pendingList = pendingStudentMapper.selectList(
            new LambdaQueryWrapper<PendingStudent>());  // 无条件查询整个队列表！
    
    for (PendingStudent pending : pendingList) {
        Student student = studentMapper.selectById(pending.getStudentId());
        // 2. 实际处理条件
        if (student == null 
            || student.getBedId() != null) {  // 跳过已分配床位的学生
            continue;
        }
        // 分配逻辑...
    }
}
```

**处理的学生范围结论：**
1. ✅ 必须在 `pending_student` 队列表中存在记录
2. ✅ 学生 `bed_id` 必须为 `NULL`（确实未分配）
3. ❌ **不按校区过滤** - 即使前端选择了A校区，B校区的队列学生也会被处理！
4. ❌ **不按院系/专业/年级/班级过滤** - 前端筛选条件仅影响列表显示，不影响一键分配

---

### 2.3 如何筛房？

**代码位置：** `AllocationServiceImpl.java:160-185` + `RoomMapper.xml:54-68`

#### 第一步：按性别确定房间类型
```java
// AllocationServiceImpl.java:160
Integer roomType = (student.getGender() != null && student.getGender() == 2) ? 2 : 1;
// 女生 → roomType=2，男生 → roomType=1
```

#### 第二步：查询可用房间
```java
// AllocationServiceImpl.java:162
List<Room> availableRooms = roomMapper.selectAvailableRooms(campusId, roomType);
```

**RoomMapper.xml 筛选逻辑：**
```sql
SELECT r.*, b.building_name, b.campus_id, c.campus_name
FROM room r
LEFT JOIN building b ON r.building_id = b.id AND b.deleted = 0
LEFT JOIN campus c ON b.campus_id = c.id AND c.deleted = 0
WHERE r.deleted = 0
  -- 1. 按校区筛选（前端传入的campusId生效）
  <if test="campusId != null">
    AND b.campus_id = #{campusId}
  </if>
  -- 2. 按房间类型筛选（男生/女生/混合）
  <if test="roomType != null">
    AND (r.room_type = #{roomType} OR r.room_type = 3)  -- room_type=3表示混合寝室
  </if>
  -- 3. 房间至少有1个空闲床位
  AND (SELECT COUNT(*) FROM bed bd WHERE bd.room_id = r.id AND bd.status = 0 AND bd.deleted = 0) > 0
ORDER BY r.room_code  -- 按房间代码排序，优先分配小房间号
```

#### 第三步：分配第一个可用床位
```java
// AllocationServiceImpl.java:164-185
for (Room room : availableRooms) {
    // 查询该房间下 status=0（空闲）的床位
    List<Bed> beds = bedMapper.selectList(
            new LambdaQueryWrapper<Bed>()
                    .eq(Bed::getRoomId, room.getId())
                    .eq(Bed::getStatus, 0));
    if (!beds.isEmpty()) {
        Bed bed = beds.get(0);  // 取第一个床位（床位号最小的）
        // 执行分配...
        break;
    }
}
```

**筛房总结：**
| 筛选维度 | 说明 |
|---------|------|
| **校区** | ✅ 按前端选择的校区过滤（通过building.campus_id关联） |
| **性别** | ✅ 按学生性别匹配房间类型（男→1，女→2，混合3也可用） |
| **房间顺序** | ✅ 按 `room_code` 升序，优先分配房间号小的 |
| **床位顺序** | ✅ 按床位ID（隐含床位号）升序，取第一个空闲床位 |
| **空闲状态** | ✅ 只分配 `bed.status = 0` 的床位 |

---

### 2.4 会改哪些字段？

**代码位置：** `AllocationServiceImpl.java:171-178`

#### 修改1：床位表（bed）
```java
Bed bed = beds.get(0);
bed.setStatus(1);  // 0→空闲，1→已占用
bedMapper.updateById(bed);
```

| 字段 | 原值 | 新值 | 说明 |
|-----|------|------|------|
| `bed.status` | 0 | 1 | 床位状态从空闲变为已占用 |
| `bed.update_time` | - | 当前时间 | MyBatis-Plus自动填充 |

#### 修改2：学生表（student）
```java
student.setBedId(bed.getId());  // 设置床位外键
if (campusId != null) {
    student.setCampusId(campusId);  // 强制更新学生所属校区！
}
studentMapper.updateById(student);
```

| 字段 | 原值 | 新值 | 说明 |
|-----|------|------|------|
| `student.bed_id` | NULL | bed.getId() | 关联分配的床位 |
| `student.campus_id` | 原值 | campusId | **强制覆盖为分配校区**（可能与原校区不同！） |
| `student.update_time` | - | 当前时间 | MyBatis-Plus自动填充 |

---

### 2.5 会删哪些记录？

**代码位置：** `AllocationServiceImpl.java:180`

```java
pendingStudentMapper.deleteById(pending.getId());
```

**删除的记录：**
- 表：`pending_student`
- 条件：`id = pending.getId()`（物理删除？还是逻辑删除？）

查看实体定义 `PendingStudent.java`：
```java
@TableLogic
private Integer deleted;
```

**结论：逻辑删除**
- 不会真的删除数据库记录
- 只是将 `pending_student.deleted` 字段从 `0` 设置为 `1`
- 后续查询时会自动过滤 `deleted = 1` 的记录

---

## 三、链路中最容易被忽略的隐含风险点

### 风险点1：待分配学生不按校区过滤（最严重）

**问题代码：** `AllocationServiceImpl.java:147-148`
```java
List<PendingStudent> pendingList = pendingStudentMapper.selectList(
        new LambdaQueryWrapper<PendingStudent>());  // 没有任何过滤条件！
```

**风险描述：**
- 前端选择了"东校区"并点击一键分配
- 但后端查询了**所有校区**的待分配学生
- 如果"西校区"有待分配学生，他们会被：
  1. 分配到"东校区"的房间
  2. 学生的 `campus_id` 被强制改为"东校区"
- 导致跨校区分配，数据严重不一致

**影响范围：** 极高 - 所有使用一键分配的场景
**严重程度：** 严重 - 业务逻辑错误 + 数据污染

---

### 风险点2：学生所属校区被强制覆盖

**问题代码：** `AllocationServiceImpl.java:175-177`
```java
if (campusId != null) {
    student.setCampusId(campusId);  // 无条件覆盖！
}
```

**风险描述：**
- 学生原本属于A校区但未分配床位
- 管理员在B校区页面点击一键分配
- 学生的 `campus_id` 被强制改为B校区
- 没有任何校验和提示

**影响范围：** 高
**严重程度：** 严重 - 学生所属组织关系被篡改

---

### 风险点3：房间有空闲床位但床位查询可能并发冲突

**问题代码：** `AllocationServiceImpl.java:162-172`
```java
List<Room> availableRooms = roomMapper.selectAvailableRooms(campusId, roomType);
// ... 中间有时间窗口 ...
List<Bed> beds = bedMapper.selectList(...);  // 再次查询床位状态
```

**风险描述：**
- 高并发情况下，多个分配请求同时查询到同一个房间有空闲
- 第一个请求分配后床位状态变为1
- 第二个请求可能在状态更新前也查询到该床位空闲
- 导致"超卖"：同一个床位被分配给多个学生

**防护措施：** 代码中无乐观锁、无悲观锁、无分布式锁
**影响范围：** 中（并发量高时出现）
**严重程度：** 中 - 分配冲突需要人工处理

---

### 风险点4：循环中单条更新，性能差且无批量失败处理

**问题代码：** `AllocationServiceImpl.java:154-189`
```java
for (PendingStudent pending : pendingList) {
    // 每条记录执行多次单表查询+多次单表更新
    studentMapper.selectById(...);
    roomMapper.selectAvailableRooms(...);
    bedMapper.selectList(...);
    bedMapper.updateById(...);
    studentMapper.updateById(...);
    pendingStudentMapper.deleteById(...);
}
```

**风险描述：**
- 1000个学生待分配 → 至少产生6000次数据库交互
- ❗ **业务失败（无可用床位）：** 只打warn日志，继续分配下一个，已分配的不会回滚（这是预期行为）
- ❗ **系统异常（数据库错误等）：** 整个事务回滚，**已分配的学生也会回滚**（因为有`@Transactional`注解）
- 无失败学生记录和重试机制，无法追踪哪些学生分配失败
- 大数量分配时可能导致事务超时

**影响范围：** 中（大数据量时）
**严重程度：** 中 - 性能问题 + 部分失败无追踪

---

### 风险点5：待分配队列脏数据导致统计不准确

**问题代码：** `StudentMapper.xml:96-134`
```sql
SELECT s.*, ...
FROM student s
INNER JOIN pending_student ps ON s.id = ps.student_id AND ps.deleted = 0
-- 没有 AND s.bed_id IS NULL 过滤条件！
```

**风险描述：**
- 导入队列时确实检查了 `bed_id IS NULL`
- 但导入后学生被分配床位时，只有通过 `assign()` 方法分配才会自动从队列删除
- 通过调宿、退宿后重新分配、直接修改数据库等方式分配床位，队列记录不会自动移除
- 导致队列统计数字（人数、性别统计）偏高
- 管理员看到队列有100人待分配，实际可能只有80人真的未分配

**影响范围：** 中 - 影响统计准确性和管理员判断
**严重程度：** 中 - 数据不一致但不影响核心分配逻辑（一键分配会跳过已分配学生）

---

### 风险点6：混合寝室（room_type=3）可能导致男女混住

**问题代码：** `RoomMapper.xml:63-65`
```sql
<if test="roomType != null">
  AND (r.room_type = #{roomType} OR r.room_type = 3)
</if>
```

**风险描述：**
- 房间类型3表示"混合寝室"
- 男生分配时能查到混合寝室，女生分配时也能查到
- 如果先分配了一个男生到混合寝室，后续女生也可能被分配进来
- 代码中没有检查房间内已有学生的性别

**影响范围：** 中（使用混合寝室时）
**严重程度：** 高 - 违反住宿管理基本规则

---

## 四、总结与建议

### 4.1 核心架构问题
系统采用了"双状态源"设计：
1. `student.bed_id` - 真实分配状态
2. `pending_student` - 待分配队列状态

这种设计的**优点**：
- 可以灵活选择部分学生进行分配
- 分配过程不影响主表查询

这种设计的**缺点**：
- 状态同步需要人工维护，容易不一致
- 增加了代码复杂度和出错概率

### 4.2 急需修复的BUG
按优先级排序：
1. ✅ **一键分配时按校区过滤待分配学生** - 在 `pendingStudentMapper.selectList()` 中添加校区过滤条件
2. ✅ **学生校区强制覆盖逻辑优化** - 增加校区一致性校验或仅在为空时设置
3. ✅ **待分配队列查询增加 bed_id IS NULL 过滤** - 在 `selectPendingStudentPage` SQL 中添加该条件，确保队列只显示真正未分配的学生
4. ✅ **调宿、退宿时同步清理队列记录** - 在 `transfer()` 和 `checkout()` 方法中添加队列清理逻辑
5. ✅ **混合寝室性别一致性检查** - 分配前检查房间内已有学生的性别
6. ✅ **床位分配并发控制** - 添加乐观锁版本号或使用数据库行级锁

### 4.3 代码优化建议
1. 待分配学生查询时应支持更多过滤条件（院系、专业等）
2. 批量分配采用批量查询和批量更新，减少数据库交互
3. 增加分配失败的记录和重试机制
4. 完善分配日志，记录分配前后的状态变化
