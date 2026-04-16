# 宿舍管理系统 - 项目设计文档

## 1. 系统架构

```mermaid
flowchart TD
    subgraph Frontend["前端 (Vue 3 + Element Plus)"]
        A[登录页面] --> B[主布局]
        B --> C[楼栋管理]
        B --> D[寝室管理]
        B --> E[住宿分配]
        B --> F[学生信息管理]
        B --> G[考勤管理]
        B --> H[仪表盘]
    end

    subgraph Backend["后端 (Spring Boot 2.7.6)"]
        I[Controller Layer] --> J[Service Layer]
        J --> K[Mapper Layer / MyBatis]
        J --> L[Redis Cache]
        K --> M[(MySQL Database)]
    end

    subgraph Infra["基础设施"]
        N[Nginx] --> Frontend
        Frontend --> |HTTP/REST API| Backend
    end
```

## 2. ER 图

```mermaid
erDiagram
    CAMPUS ||--o{ BUILDING : contains
    BUILDING ||--o{ ROOM : contains
    ROOM ||--o{ BED : contains
    BED ||--o| STUDENT : occupies
    STUDENT }o--|| DEPARTMENT : belongs_to
    STUDENT }o--|| MAJOR : studies
    STUDENT }o--|| CLASS_INFO : in_class
    BUILDING ||--o| SYS_USER : managed_by
    ATTENDANCE_RULE ||--o{ ATTENDANCE_POINT : has
    ATTENDANCE_RECORD }o--|| STUDENT : records
    ATTENDANCE_RECORD }o--|| ATTENDANCE_POINT : at_point

    CAMPUS {
        bigint id PK
        varchar campus_code
        varchar campus_name
        varchar description
        datetime create_time
    }

    BUILDING {
        bigint id PK
        varchar building_code
        varchar building_name
        int building_type "1-教学楼 2-宿舍楼"
        bigint campus_id FK
        int floor_count
        int dorm_type "1-男 2-女 3-混合"
        bigint manager_id FK
        varchar description
        datetime create_time
    }

    ROOM {
        bigint id PK
        varchar room_code
        varchar room_name
        bigint building_id FK
        int floor_number
        int room_type "1-男寝 2-女寝 3-混合寝"
        int bed_count
        varchar description
        datetime create_time
    }

    BED {
        bigint id PK
        varchar bed_code
        bigint room_id FK
        int bed_number
        int status "0-空闲 1-占用"
    }

    STUDENT {
        bigint id PK
        varchar student_no
        varchar name
        int gender "1-男 2-女"
        bigint department_id FK
        bigint major_id FK
        bigint class_id FK
        varchar grade
        varchar phone
        varchar education
        varchar student_type
        bigint bed_id FK
        datetime create_time
    }

    DEPARTMENT {
        bigint id PK
        varchar dept_code
        varchar dept_name
    }

    MAJOR {
        bigint id PK
        varchar major_code
        varchar major_name
        bigint department_id FK
    }

    CLASS_INFO {
        bigint id PK
        varchar class_code
        varchar class_name
        bigint major_id FK
        varchar grade
    }

    PENDING_STUDENT {
        bigint id PK
        bigint student_id FK
        datetime create_time
    }

    ATTENDANCE_RULE {
        bigint id PK
        varchar rule_name
        varchar rule_type
        time check_in_start
        time check_in_end
        int status
        varchar description
        datetime create_time
    }

    ATTENDANCE_POINT {
        bigint id PK
        varchar point_name
        varchar point_code
        varchar location
        bigint building_id FK
        bigint rule_id FK
        int status
        varchar description
        datetime create_time
    }

    ATTENDANCE_RECORD {
        bigint id PK
        bigint student_id FK
        bigint point_id FK
        datetime check_time
        int check_type "1-人脸 2-刷卡"
        int status "1-正常 2-迟到 3-缺勤"
        varchar face_image_url
        datetime create_time
    }

    SYS_USER {
        bigint id PK
        varchar username
        varchar password
        varchar real_name
        varchar employee_no
        varchar phone
        int role "1-管理员 2-宿管员"
        int status
        datetime create_time
    }
```

## 3. 接口清单

### 3.1 认证模块 (AuthController)
| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /api/auth/login | 用户登录 |
| POST | /api/auth/logout | 用户登出 |
| GET  | /api/auth/info | 获取当前用户信息 |

### 3.2 校区管理 (CampusController)
| 方法 | 路径 | 说明 |
|------|------|------|
| GET  | /api/campus/list | 获取校区列表 |
| POST | /api/campus | 添加校区 |

### 3.3 楼栋管理 (BuildingController)
| 方法 | 路径 | 说明 |
|------|------|------|
| GET  | /api/building/page | 分页查询楼栋 |
| GET  | /api/building/{id} | 获取楼栋详情 |
| POST | /api/building | 添加楼栋 |
| PUT  | /api/building | 编辑楼栋 |
| DELETE | /api/building/{id} | 删除楼栋 |
| DELETE | /api/building/batch | 批量删除楼栋 |
| POST | /api/building/import | 导入楼栋 |
| GET  | /api/building/export | 导出楼栋 |
| GET  | /api/building/template | 下载导入模板 |
| GET  | /api/building/list | 获取楼栋列表(下拉用) |

### 3.4 寝室管理 (RoomController)
| 方法 | 路径 | 说明 |
|------|------|------|
| GET  | /api/room/page | 分页查询寝室 |
| GET  | /api/room/{id} | 获取寝室详情 |
| POST | /api/room | 添加寝室 |
| POST | /api/room/batch | 批量添加寝室 |
| PUT  | /api/room | 编辑寝室 |
| DELETE | /api/room/{id} | 删除寝室 |
| DELETE | /api/room/batch | 批量删除寝室 |
| POST | /api/room/import | 导入寝室 |
| GET  | /api/room/export | 导出寝室 |
| GET  | /api/room/template | 下载导入模板 |

### 3.5 住宿分配 (AllocationController)
| 方法 | 路径 | 说明 |
|------|------|------|
| GET  | /api/allocation/students/page | 分页查询住宿人员 |
| POST | /api/allocation/assign | 分配床位 |
| POST | /api/allocation/transfer | 调宿 |
| POST | /api/allocation/checkout | 退宿 |
| POST | /api/allocation/auto-assign | 一键分配 |
| GET  | /api/allocation/available-rooms | 获取可用房间 |

### 3.6 待分配学生管理 (PendingStudentController)
| 方法 | 路径 | 说明 |
|------|------|------|
| GET  | /api/pending-student/page | 分页查询待分配学生 |
| GET  | /api/pending-student/stats | 获取待分配学生统计 |
| POST | /api/pending-student/import-all | 一键导入所有未分配学生 |
| POST | /api/pending-student/add | 按条件添加待分配学生 |
| POST | /api/pending-student/import | 文件导入待分配学生 |
| GET  | /api/pending-student/export | 导出待分配学生 |
| DELETE | /api/pending-student/{id} | 删除待分配学生 |
| DELETE | /api/pending-student/batch | 批量删除待分配学生 |

### 3.7 学生信息管理 (StudentController)
| 方法 | 路径 | 说明 |
|------|------|------|
| GET  | /api/student/page | 分页查询学生 |
| GET  | /api/student/{id} | 获取学生详情 |
| POST | /api/student | 添加学生 |
| PUT  | /api/student | 编辑学生 |
| GET  | /api/student/unallocated | 获取未分配学生列表 |
| POST | /api/student/import | 导入学生 |
| GET  | /api/student/export | 导出学生 |
| GET  | /api/student/template | 下载导入模板 |

### 3.8 考勤管理 (AttendanceController)
| 方法 | 路径 | 说明 |
|------|------|------|
| GET  | /api/attendance/rule/page | 分页查询考勤规则 |
| POST | /api/attendance/rule | 添加考勤规则 |
| PUT  | /api/attendance/rule | 编辑考勤规则 |
| DELETE | /api/attendance/rule/{id} | 删除考勤规则 |
| GET  | /api/attendance/point/page | 分页查询考勤点 |
| POST | /api/attendance/point | 添加考勤点 |
| PUT  | /api/attendance/point | 编辑考勤点 |
| DELETE | /api/attendance/point/{id} | 删除考勤点 |
| GET  | /api/attendance/record/page | 分页查询考勤记录 |
| POST | /api/attendance/face-check | 人脸考勤签到 |

> **说明**：人脸考勤当前为模拟打卡（前端上传图片调用接口），数据结构与 API 已支持人脸/刷卡类型。门禁设备集成需根据实际硬件 SDK/协议进行后续对接。

### 3.9 组织架构 (OrganizationController)
| 方法 | 路径 | 说明 |
|------|------|------|
| GET  | /api/org/departments | 获取院系列表 |
| GET  | /api/org/majors | 获取专业列表 |
| GET  | /api/org/classes | 获取班级列表 |
| GET  | /api/org/tree | 获取组织架构树 |

## 4. UI/UX 规范

### 配色方案
- 主背景色: `#F5F7FA`
- 主面板/卡片色: `#FFFFFF`
- 主功能色(按钮/强调): `#FF7A45`
- 辅助色(成功): `#52C41A`
- 辅助色(错误): `#F5222D`
- 文本主色: `#333333`
- 文本次色: `#8C8C8C`
- 边框/分割线: `#EEEEEE`

### 布局规范
- 左侧导航栏宽度: 200px
- 内容区 Padding: 24px
- 卡片圆角: 8px
- 卡片阴影: `0 2px 12px rgba(0, 0, 0, 0.06)`
- 间距基数: 8px (8/16/24/32)

### 字体规范
- 主标题: 20px, 600 weight, `#333333`
- 副标题: 16px, 500 weight, `#333333`
- 正文: 14px, 400 weight, `#333333`
- 辅助文字: 12px, 400 weight, `#8C8C8C`
