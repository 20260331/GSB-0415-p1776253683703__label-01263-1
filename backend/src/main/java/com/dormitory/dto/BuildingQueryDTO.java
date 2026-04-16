package com.dormitory.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;

@Data
public class BuildingQueryDTO {
    private Long campusId;
    private String buildingCode;
    private String buildingName;
    private Integer buildingType;
    @Min(value = 1, message = "页码最小为1")
    private Integer current = 1;
    @Min(value = 1, message = "每页数量最小为1")
    @Max(value = 500, message = "每页数量最大为500")
    private Integer size = 10;
}
