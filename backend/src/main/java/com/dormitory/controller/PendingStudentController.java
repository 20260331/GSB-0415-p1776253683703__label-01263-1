package com.dormitory.controller;

import com.dormitory.common.PageResult;
import com.dormitory.common.Result;
import com.dormitory.entity.Student;
import com.dormitory.service.PendingStudentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/pending-student")
public class PendingStudentController {

    @Resource
    private PendingStudentService pendingStudentService;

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
        return Result.success(pendingStudentService.page(current, size, campusId,
                departmentId, majorId, grade, classId, gender, name, studentNo));
    }

    @GetMapping("/stats")
    public Result<Map<String, Long>> getStats(@RequestParam(required = false) Long campusId) {
        return Result.success(pendingStudentService.getStats(campusId));
    }

    @PostMapping("/import-all")
    public Result<Void> importAll() {
        pendingStudentService.importAll();
        return Result.success();
    }

    @PostMapping("/add")
    public Result<Void> addByCondition(@RequestParam(required = false) Long departmentId,
                                       @RequestParam(required = false) Long majorId,
                                       @RequestParam(required = false) String grade,
                                       @RequestParam(required = false) Long classId) {
        pendingStudentService.addByCondition(departmentId, majorId, grade, classId);
        return Result.success();
    }

    @PostMapping("/add-by-ids")
    public Result<Void> addByIds(@RequestBody List<Long> studentIds) {
        pendingStudentService.addByIds(studentIds);
        return Result.success();
    }

    @PostMapping("/import")
    public Result<List<String>> importFromFile(@RequestParam(value = "file", required = true) MultipartFile file) {
        List<String> errors = pendingStudentService.importFromFile(file);
        if (errors.isEmpty()) {
            return Result.success("导入成功", errors);
        }
        return Result.success("数据校验不通过，一条数据不通过则整个文件导入失败，请修正后重试", errors);
    }

    @GetMapping("/template")
    public void downloadTemplate(HttpServletResponse response) {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment;filename=pending_student_template.xlsx");
        pendingStudentService.downloadTemplate(response);
    }

    @GetMapping("/export")
    public void export(@RequestParam(required = false) Long campusId,
                       @RequestParam(required = false) Long departmentId,
                       @RequestParam(required = false) Long majorId,
                       @RequestParam(required = false) String grade,
                       @RequestParam(required = false) Long classId,
                       @RequestParam(required = false) Integer gender,
                       @RequestParam(required = false) String name,
                       @RequestParam(required = false) String studentNo,
                       HttpServletResponse response) {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment;filename=pending_students.xlsx");
        pendingStudentService.export(campusId, departmentId, majorId, grade,
                classId, gender, name, studentNo, response);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        pendingStudentService.delete(id);
        return Result.success();
    }

    @DeleteMapping("/batch")
    public Result<Void> batchDelete(@RequestBody List<Long> ids) {
        pendingStudentService.batchDelete(ids);
        return Result.success();
    }
}
