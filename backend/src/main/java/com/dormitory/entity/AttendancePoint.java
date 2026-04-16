package com.dormitory.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("attendance_point")
public class AttendancePoint {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String pointName;
    private String pointCode;
    private String location;
    private Long buildingId;
    private Long ruleId;
    private String deviceSn;
    private Integer status;
    private String description;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;

    @TableField(exist = false)
    private String buildingName;
    @TableField(exist = false)
    private String ruleName;
}
