package com.dormitory.dto;

import lombok.Data;

import javax.validation.constraints.*;

@Data
public class RoomBatchDTO {
    @NotNull(message = "所属校区不能为空")
    private Long campusId;

    @NotNull(message = "所属楼栋不能为空")
    private Long buildingId;

    @NotNull(message = "起始楼层不能为空")
    @Min(value = 1, message = "起始楼层最小为1")
    private Integer startFloor;

    @NotNull(message = "终止楼层不能为空")
    private Integer endFloor;

    @NotNull(message = "每层寝室数量不能为空")
    @Min(value = 1, message = "每层寝室数量最小为1")
    private Integer roomsPerFloor;

    @NotNull(message = "寝室类型不能为空")
    private Integer roomType;

    @NotNull(message = "床位数量不能为空")
    @Min(value = 1, message = "床位数量最小为1")
    @Max(value = 18, message = "床位数量最大为18")
    private Integer bedCount;

    @Size(max = 100, message = "描述最大100个字符")
    private String description;
}
