package com.dormitory.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("student")
public class Student {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String studentNo;
    private String name;
    private Integer gender;
    private Long departmentId;
    private Long majorId;
    private Long classId;
    private String grade;
    private String phone;
    private String education;
    private String studentType;
    private Long bedId;
    private Long campusId;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;

    @TableField(exist = false)
    private String departmentName;
    @TableField(exist = false)
    private String majorName;
    @TableField(exist = false)
    private String className;
    @TableField(exist = false)
    private String bedInfo;
    @TableField(exist = false)
    private String campusName;
}
