package com.dormitory.dto;

import lombok.Data;

import javax.validation.constraints.*;

@Data
public class BuildingDTO {
    private Long id;

    @NotNull(message = "楼栋类型不能为空")
    private Integer buildingType;

    @NotNull(message = "所属校区不能为空")
    private Long campusId;

    @NotBlank(message = "楼栋编号不能为空")
    private String buildingCode;

    @NotBlank(message = "楼栋名称不能为空")
    @Pattern(regexp = "^[\\u4e00-\\u9fa5a-zA-Z0-9_\\-]+$", message = "楼栋名称不能包含特殊字符")
    private String buildingName;

    @NotNull(message = "主体层高不能为空")
    @Min(value = 1, message = "主体层高最小为1")
    @Max(value = 30, message = "主体层高最大为30")
    private Integer floorCount;

    private Integer dormType;
    private Long managerId;
    /** 宿管员学工号（可选，填写时后端根据学工号查找并设置 managerId） */
    private String managerEmployeeNo;

    @Size(max = 100, message = "描述最大100个字符")
    private String description;
}
