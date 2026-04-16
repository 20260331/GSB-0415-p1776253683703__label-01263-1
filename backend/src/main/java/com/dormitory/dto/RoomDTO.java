package com.dormitory.dto;

import lombok.Data;

import javax.validation.constraints.*;

@Data
public class RoomDTO {
    private Long id;

    @NotNull(message = "所属校区不能为空")
    private Long campusId;

    @NotNull(message = "所属楼栋不能为空")
    private Long buildingId;

    @NotBlank(message = "寝室编号不能为空")
    private String roomCode;

    @NotBlank(message = "寝室名称不能为空")
    private String roomName;

    @NotNull(message = "所属楼层不能为空")
    private Integer floorNumber;

    @NotNull(message = "寝室类型不能为空")
    private Integer roomType;

    @NotNull(message = "床位数量不能为空")
    @Min(value = 1, message = "床位数量最小为1")
    @Max(value = 18, message = "床位数量最大为18")
    private Integer bedCount;

    @Size(max = 100, message = "描述最大100个字符")
    private String description;
}
