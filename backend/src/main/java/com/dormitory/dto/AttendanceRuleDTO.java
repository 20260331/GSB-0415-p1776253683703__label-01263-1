package com.dormitory.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@Data
public class AttendanceRuleDTO {
    private Long id;

    @NotBlank(message = "规则名称不能为空")
    @JsonProperty("ruleName")
    @JsonAlias({"rule_name"})
    private String ruleName;

    @NotBlank(message = "规则类型不能为空")
    @JsonProperty("ruleType")
    @JsonAlias({"rule_type"})
    private String ruleType;

    @NotNull(message = "签到开始时间不能为空")
    @JsonProperty("checkInStart")
    @JsonAlias({"check_in_start"})
    private String checkInStart;

    @NotNull(message = "签到结束时间不能为空")
    @JsonProperty("checkInEnd")
    @JsonAlias({"check_in_end"})
    private String checkInEnd;

    private Integer lateMinutes = 15;
    private Integer status = 1;
    private String description;
}
