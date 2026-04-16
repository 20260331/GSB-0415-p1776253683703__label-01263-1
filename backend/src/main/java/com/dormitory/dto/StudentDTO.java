package com.dormitory.dto;

import lombok.Data;

import javax.validation.constraints.*;

@Data
public class StudentDTO {
    private Long id;

    @NotBlank(message = "学号不能为空")
    @Pattern(regexp = "^\\d+$", message = "学号只能填写数字")
    @Size(max = 50)
    private String studentNo;

    @NotBlank(message = "姓名不能为空")
    @Size(max = 50)
    private String name;

    @NotNull(message = "性别不能为空")
    @Min(value = 1, message = "性别：1-男 2-女")
    @Max(value = 2, message = "性别：1-男 2-女")
    private Integer gender;

    @NotNull(message = "所属校区不能为空")
    private Long campusId;

    private Long departmentId;
    private Long majorId;
    private Long classId;

    @Size(max = 20)
    private String grade;

    @Pattern(regexp = "^(|1[3-9]\\d{9})$", message = "手机号格式不正确，请输入11位有效手机号")
    @Size(max = 20)
    private String phone;

    @Size(max = 20)
    private String education;

    @Size(max = 20)
    private String studentType;
}
