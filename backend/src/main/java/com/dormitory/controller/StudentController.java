package com.dormitory.controller;

import com.dormitory.common.PageResult;
import com.dormitory.common.Result;
import com.dormitory.dto.ImportResultDTO;
import com.dormitory.dto.StudentDTO;
import com.dormitory.entity.Student;
import com.dormitory.service.StudentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/student")
public class StudentController {

    @Resource
    private StudentService studentService;

    @GetMapping("/page")
    public Result<PageResult<Student>> page(
            @RequestParam(required = false) Long campusId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long majorId,
            @RequestParam(required = false) String grade,
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) Integer gender,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String studentNo,
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size) {
        return Result.success(studentService.page(current, size, campusId,
                departmentId, majorId, grade, classId, gender, name, studentNo));
    }

    @GetMapping("/{id}")
    public Result<Student> getById(@PathVariable Long id) {
        return Result.success(studentService.getById(id));
    }

    @PostMapping
    public Result<Void> add(@Valid @RequestBody StudentDTO dto) {
        studentService.add(dto);
        return Result.success();
    }

    @PutMapping
    public Result<Void> update(@Valid @RequestBody StudentDTO dto) {
        studentService.update(dto);
        return Result.success();
    }

    @GetMapping("/unallocated")
    public Result<List<Student>> getUnallocated(
            @RequestParam(required = false) Long campusId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long majorId,
            @RequestParam(required = false) String grade,
            @RequestParam(required = false) Long classId) {
        return Result.success(studentService.getUnallocated(campusId, departmentId,
                majorId, grade, classId));
    }

    @PostMapping("/import")
    public Result<ImportResultDTO> importStudents(@RequestParam(value = "file", required = true) MultipartFile file) {
        ImportResultDTO result = studentService.importStudents(file);
        return Result.success(result.getSummary(), result);
    }

    @GetMapping("/export")
    public void exportStudents(
            @RequestParam(required = false) Long campusId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long majorId,
            @RequestParam(required = false) String grade,
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) Integer gender,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String studentNo,
            @RequestParam(required = false) List<Long> ids,
            HttpServletResponse response) {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment;filename=students.xlsx");
        studentService.exportStudents(campusId, departmentId, majorId, grade, classId,
                gender, name, studentNo, ids, response);
    }

    @GetMapping("/template")
    public void downloadTemplate(HttpServletResponse response) {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment;filename=student_template.xlsx");
        studentService.downloadTemplate(response);
    }
}
