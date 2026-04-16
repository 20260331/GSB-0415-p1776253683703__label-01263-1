package com.dormitory.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@Data
public class FaceCheckDTO {
    @NotBlank(message = "学号不能为空")
    private String studentNo;

    @NotNull(message = "考勤点不能为空")
    private Long pointId;

    /** 人脸图片，支持 base64 或 URL，可选 */
    private String faceImageUrl;
}
