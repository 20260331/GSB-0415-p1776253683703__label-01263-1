package com.dormitory.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

@Data
public class AllocationDTO {
    @NotNull(message = "学生ID不能为空")
    private Long studentId;

    @NotNull(message = "床位ID不能为空")
    private Long bedId;
}
