package com.dormitory.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.dormitory.dto.AvailableBedVO;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("room")
public class Room {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String roomCode;
    private String roomName;
    private Long buildingId;
    private Integer floorNumber;
    private Integer roomType;
    private Integer bedCount;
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
    private String campusName;
    @TableField(exist = false)
    private Long campusId;
    @TableField(exist = false)
    private List<AvailableBedVO> availableBeds;
}
