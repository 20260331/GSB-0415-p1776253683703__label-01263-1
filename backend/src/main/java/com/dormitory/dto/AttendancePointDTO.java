package com.dormitory.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@Data
public class AttendancePointDTO {
    private Long id;

    @NotBlank(message = "考勤点名称不能为空")
    private String pointName;

    @NotBlank(message = "考勤点编号不能为空")
    private String pointCode;

    private String location;

    @NotNull(message = "所属楼栋不能为空")
    private Long buildingId;

    private Long ruleId;
    private String deviceSn;
    private Integer status = 1;
    private String description;
}
