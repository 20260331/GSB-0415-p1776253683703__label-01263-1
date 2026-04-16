package com.dormitory.controller;

import com.dormitory.common.PageResult;
import com.dormitory.common.Result;
import com.dormitory.dto.AttendancePointDTO;
import com.dormitory.dto.AttendanceRuleDTO;
import com.dormitory.dto.FaceCheckDTO;
import com.dormitory.entity.AttendancePoint;
import com.dormitory.entity.AttendanceRecord;
import com.dormitory.entity.AttendanceRule;
import com.dormitory.service.AttendanceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;

@Slf4j
@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    @Resource
    private AttendanceService attendanceService;

    @GetMapping("/rule/page")
    public Result<PageResult<AttendanceRule>> rulePage(
            @RequestParam(required = false) String ruleName,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size) {
        return Result.success(attendanceService.rulePage(current, size, ruleName, status));
    }

    @PostMapping("/rule")
    public Result<Void> addRule(@Valid @RequestBody AttendanceRuleDTO dto) {
        attendanceService.addRule(dto);
        return Result.success();
    }

    @PutMapping("/rule")
    public Result<Void> updateRule(@Valid @RequestBody AttendanceRuleDTO dto) {
        attendanceService.updateRule(dto);
        return Result.success();
    }

    @PatchMapping("/rule/{id}/status")
    public Result<Void> updateRuleStatus(@PathVariable Long id, @RequestParam Integer status) {
        attendanceService.updateRuleStatus(id, status);
        return Result.success();
    }

    @DeleteMapping("/rule/{id}")
    public Result<Void> deleteRule(@PathVariable Long id) {
        attendanceService.deleteRule(id);
        return Result.success();
    }

    @GetMapping("/point/page")
    public Result<PageResult<AttendancePoint>> pointPage(
            @RequestParam(required = false) String pointName,
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size) {
        return Result.success(attendanceService.pointPage(current, size, pointName, buildingId, status));
    }

    @PostMapping("/point")
    public Result<Void> addPoint(@Valid @RequestBody AttendancePointDTO dto) {
        attendanceService.addPoint(dto);
        return Result.success();
    }

    @PutMapping("/point")
    public Result<Void> updatePoint(@Valid @RequestBody AttendancePointDTO dto) {
        attendanceService.updatePoint(dto);
        return Result.success();
    }

    @PatchMapping("/point/{id}/status")
    public Result<Void> updatePointStatus(@PathVariable Long id, @RequestParam Integer status) {
        attendanceService.updatePointStatus(id, status);
        return Result.success();
    }

    @DeleteMapping("/point/{id}")
    public Result<Void> deletePoint(@PathVariable Long id) {
        attendanceService.deletePoint(id);
        return Result.success();
    }

    @GetMapping("/record/page")
    public Result<PageResult<AttendanceRecord>> recordPage(
            @RequestParam(required = false) String studentNo,
            @RequestParam(required = false) String studentName,
            @RequestParam(required = false) Long pointId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size) {
        return Result.success(attendanceService.recordPage(current, size, studentNo,
                studentName, pointId, status, startDate, endDate));
    }

    @PostMapping("/face-check")
    public Result<Void> faceCheck(@Valid @RequestBody FaceCheckDTO dto) {
        attendanceService.faceCheck(dto);
        return Result.success();
    }
}
