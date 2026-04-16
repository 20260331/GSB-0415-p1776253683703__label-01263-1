-- 宿舍管理系统 数据库建表脚本
-- 字符集统一使用 utf8mb4 避免中文乱码

SET NAMES utf8mb4;
SET CHARACTER_SET_CLIENT = utf8mb4;
SET CHARACTER_SET_RESULTS = utf8mb4;
SET CHARACTER_SET_CONNECTION = utf8mb4;

CREATE DATABASE IF NOT EXISTS dormitory_db
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_general_ci;

USE dormitory_db;

-- 系统用户表
DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    password VARCHAR(255) NOT NULL COMMENT '密码(BCrypt加密)',
    real_name VARCHAR(50) COMMENT '真实姓名',
    employee_no VARCHAR(50) COMMENT '工号',
    phone VARCHAR(20) COMMENT '手机号',
    role INT NOT NULL DEFAULT 1 COMMENT '角色: 1-管理员 2-宿管员',
    status INT NOT NULL DEFAULT 1 COMMENT '状态: 0-禁用 1-启用',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0-未删除 1-已删除'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='系统用户表';

-- 校区表
DROP TABLE IF EXISTS campus;
CREATE TABLE campus (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    campus_code VARCHAR(50) NOT NULL UNIQUE COMMENT '校区编号',
    campus_name VARCHAR(100) NOT NULL UNIQUE COMMENT '校区名称',
    address VARCHAR(255) COMMENT '校区地址',
    description VARCHAR(255) COMMENT '描述',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='校区表';

-- 楼栋表
DROP TABLE IF EXISTS building;
CREATE TABLE building (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    building_code VARCHAR(50) NOT NULL UNIQUE COMMENT '楼栋编号',
    building_name VARCHAR(100) NOT NULL COMMENT '楼栋名称',
    building_type INT NOT NULL DEFAULT 1 COMMENT '楼栋类型: 1-教学楼 2-宿舍楼',
    campus_id BIGINT NOT NULL COMMENT '所属校区ID',
    floor_count INT NOT NULL DEFAULT 1 COMMENT '主体层高',
    dorm_type INT COMMENT '宿舍类型: 1-男 2-女 3-混合楼 (仅宿舍楼)',
    manager_id BIGINT COMMENT '宿管员ID (仅宿舍楼)',
    description VARCHAR(100) COMMENT '描述',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0,
    INDEX idx_campus_id (campus_id),
    INDEX idx_building_type (building_type),
    UNIQUE KEY uk_campus_building_name (campus_id, building_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='楼栋表';

-- 寝室表
DROP TABLE IF EXISTS room;
CREATE TABLE room (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    room_code VARCHAR(50) NOT NULL UNIQUE COMMENT '寝室编号',
    room_name VARCHAR(100) NOT NULL UNIQUE COMMENT '寝室名称',
    building_id BIGINT NOT NULL COMMENT '所属楼栋ID',
    floor_number INT NOT NULL COMMENT '所属楼层',
    room_type INT NOT NULL COMMENT '寝室类型: 1-男寝 2-女寝 3-混合寝',
    bed_count INT NOT NULL DEFAULT 4 COMMENT '床位数量',
    description VARCHAR(100) COMMENT '描述',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0,
    INDEX idx_building_id (building_id),
    INDEX idx_floor_number (floor_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='寝室表';

-- 床位表
DROP TABLE IF EXISTS bed;
CREATE TABLE bed (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    bed_code VARCHAR(50) NOT NULL COMMENT '床位编号',
    room_id BIGINT NOT NULL COMMENT '所属寝室ID',
    bed_number INT NOT NULL COMMENT '床位号',
    status INT NOT NULL DEFAULT 0 COMMENT '状态: 0-空闲 1-占用',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0,
    INDEX idx_room_id (room_id),
    UNIQUE KEY uk_room_bed (room_id, bed_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='床位表';

-- 院系表
DROP TABLE IF EXISTS department;
CREATE TABLE department (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    dept_code VARCHAR(50) NOT NULL UNIQUE COMMENT '院系编号',
    dept_name VARCHAR(100) NOT NULL COMMENT '院系名称',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='院系表';

-- 专业表
DROP TABLE IF EXISTS major;
CREATE TABLE major (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    major_code VARCHAR(50) NOT NULL UNIQUE COMMENT '专业编号',
    major_name VARCHAR(100) NOT NULL COMMENT '专业名称',
    department_id BIGINT NOT NULL COMMENT '所属院系ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0,
    INDEX idx_department_id (department_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='专业表';

-- 班级表
DROP TABLE IF EXISTS class_info;
CREATE TABLE class_info (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    class_code VARCHAR(50) NOT NULL UNIQUE COMMENT '班级编号',
    class_name VARCHAR(100) NOT NULL COMMENT '班级名称',
    major_id BIGINT NOT NULL COMMENT '所属专业ID',
    grade VARCHAR(20) NOT NULL COMMENT '年级',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0,
    INDEX idx_major_id (major_id),
    INDEX idx_grade (grade)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='班级表';

-- 学生表
DROP TABLE IF EXISTS student;
CREATE TABLE student (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_no VARCHAR(50) NOT NULL UNIQUE COMMENT '学号',
    name VARCHAR(50) NOT NULL COMMENT '姓名',
    gender INT NOT NULL COMMENT '性别: 1-男 2-女',
    department_id BIGINT COMMENT '院系ID',
    major_id BIGINT COMMENT '专业ID',
    class_id BIGINT COMMENT '班级ID',
    grade VARCHAR(20) NOT NULL COMMENT '年级',
    phone VARCHAR(20) COMMENT '手机号',
    education VARCHAR(20) COMMENT '学历',
    student_type VARCHAR(20) COMMENT '学生类型',
    bed_id BIGINT COMMENT '床位ID(已分配时有值)',
    campus_id BIGINT COMMENT '所属校区ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0,
    INDEX idx_department_id (department_id),
    INDEX idx_class_id (class_id),
    INDEX idx_bed_id (bed_id),
    INDEX idx_student_no (student_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学生表';

-- 待分配学生表
DROP TABLE IF EXISTS pending_student;
CREATE TABLE pending_student (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_id BIGINT NOT NULL COMMENT '学生ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_student_id (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='待分配学生表';

-- 考勤规则表
DROP TABLE IF EXISTS attendance_rule;
CREATE TABLE attendance_rule (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    rule_name VARCHAR(100) NOT NULL COMMENT '规则名称',
    rule_type VARCHAR(50) NOT NULL COMMENT '规则类型',
    check_in_start TIME COMMENT '签到开始时间',
    check_in_end TIME COMMENT '签到结束时间',
    late_minutes INT DEFAULT 15 COMMENT '迟到容忍分钟数',
    status INT NOT NULL DEFAULT 1 COMMENT '状态: 0-禁用 1-启用',
    description VARCHAR(255) COMMENT '描述',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='考勤规则表';

-- 考勤点表
DROP TABLE IF EXISTS attendance_point;
CREATE TABLE attendance_point (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    point_name VARCHAR(100) NOT NULL COMMENT '考勤点名称',
    point_code VARCHAR(50) NOT NULL UNIQUE COMMENT '考勤点编号',
    location VARCHAR(255) COMMENT '位置',
    building_id BIGINT COMMENT '所属楼栋ID',
    rule_id BIGINT COMMENT '关联考勤规则ID',
    device_sn VARCHAR(100) COMMENT '设备序列号',
    status INT NOT NULL DEFAULT 1 COMMENT '状态: 0-禁用 1-启用',
    description VARCHAR(255) COMMENT '描述',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0,
    INDEX idx_building_id (building_id),
    INDEX idx_rule_id (rule_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='考勤点表';

-- 考勤记录表
DROP TABLE IF EXISTS attendance_record;
CREATE TABLE attendance_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_id BIGINT NOT NULL COMMENT '学生ID',
    point_id BIGINT NOT NULL COMMENT '考勤点ID',
    check_time DATETIME NOT NULL COMMENT '签到时间',
    check_type INT NOT NULL DEFAULT 1 COMMENT '签到类型: 1-人脸 2-刷卡',
    status INT NOT NULL DEFAULT 1 COMMENT '状态: 1-正常 2-迟到 3-缺勤',
    face_image_url MEDIUMTEXT COMMENT '人脸图片(base64或URL)',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_student_id (student_id),
    INDEX idx_point_id (point_id),
    INDEX idx_check_time (check_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='考勤记录表';
