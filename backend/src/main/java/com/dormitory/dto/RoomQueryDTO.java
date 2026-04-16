package com.dormitory.dto;

import lombok.Data;

@Data
public class RoomQueryDTO {
    private Long campusId;
    private Long buildingId;
    private Integer floorNumber;
    private String roomName;
    private Integer current = 1;
    private Integer size = 10;
}
