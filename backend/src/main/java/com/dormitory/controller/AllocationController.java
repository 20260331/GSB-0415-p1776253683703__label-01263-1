package com.dormitory.controller;

import com.dormitory.common.PageResult;
import com.dormitory.common.Result;
import com.dormitory.dto.AllocationDTO;
import com.dormitory.entity.Room;
import com.dormitory.entity.Student;
import com.dormitory.service.AllocationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/allocation")
public class AllocationController {

    @Resource
    private AllocationService allocationService;

    @GetMapping("/students/page")
    public Result<PageResult<Student>> studentPage(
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
        return Result.success(allocationService.studentPage(current, size, campusId,
                departmentId, majorId, grade, classId, gender, name, studentNo));
    }

    @PostMapping("/assign")
    public Result<Void> assign(@Valid @RequestBody AllocationDTO dto) {
        allocationService.assign(dto);
        return Result.success();
    }

    @PostMapping("/transfer")
    public Result<Void> transfer(@RequestParam Long studentId,
                                 @RequestParam Long newBedId) {
        allocationService.transfer(studentId, newBedId);
        return Result.success();
    }

    @PostMapping("/checkout")
    public Result<Void> checkout(@RequestParam Long studentId) {
        allocationService.checkout(studentId);
        return Result.success();
    }

    @PostMapping("/auto-assign")
    public Result<Void> autoAssign(@RequestParam(required = true) Long campusId) {
        allocationService.autoAssign(campusId);
        return Result.success();
    }

    @GetMapping("/available-rooms")
    public Result<List<Room>> getAvailableRooms(@RequestParam Long campusId,
                                                @RequestParam Integer roomType) {
        return Result.success(allocationService.getAvailableRooms(campusId, roomType));
    }

    @GetMapping("/room-match-stats")
    public Result<Map<String, Long>> getRoomMatchStats(
            @RequestParam(required = false) Long campusId) {
        return Result.success(allocationService.getRoomMatchStats(campusId));
    }
}
