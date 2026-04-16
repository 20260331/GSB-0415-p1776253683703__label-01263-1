package com.dormitory.controller;

import com.dormitory.common.Result;
import com.dormitory.entity.ClassInfo;
import com.dormitory.entity.Department;
import com.dormitory.entity.Major;
import com.dormitory.service.OrganizationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/org")
public class OrganizationController {

    @Resource
    private OrganizationService organizationService;

    @GetMapping("/departments")
    public Result<List<Department>> getDepartments() {
        return Result.success(organizationService.getDepartments());
    }

    @GetMapping("/majors")
    public Result<List<Major>> getMajors(@RequestParam Long departmentId) {
        return Result.success(organizationService.getMajors(departmentId));
    }

    @GetMapping("/classes")
    public Result<List<ClassInfo>> getClasses(@RequestParam Long majorId,
                                              @RequestParam(required = false) String grade) {
        return Result.success(organizationService.getClasses(majorId, grade));
    }

    @GetMapping("/grades")
    public Result<List<String>> getGrades() {
        return Result.success(organizationService.getGrades());
    }

    @GetMapping("/tree")
    public Result<List<Map<String, Object>>> getTree() {
        return Result.success(organizationService.getTree());
    }

    @GetMapping("/area-tree")
    public Result<List<Map<String, Object>>> getAreaTree() {
        return Result.success(organizationService.getAreaTree());
    }
}
