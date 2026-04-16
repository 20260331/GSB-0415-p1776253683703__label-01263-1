package com.dormitory.dto;

import lombok.Data;

@Data
public class AvailableBedVO {
    private Long id;
    private String bedName;

    public static AvailableBedVO from(Long id, Integer bedNumber) {
        AvailableBedVO vo = new AvailableBedVO();
        vo.setId(id);
        vo.setBedName(bedNumber != null ? bedNumber + "号床" : "床位");
        return vo;
    }
}
