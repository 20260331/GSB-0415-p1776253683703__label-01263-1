package com.dormitory.controller;

import com.dormitory.common.Result;
import com.dormitory.entity.Campus;
import com.dormitory.service.CampusService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/campus")
public class CampusController {

    @Resource
    private CampusService campusService;

    @GetMapping("/list")
    public Result<List<Campus>> list() {
        return Result.success(campusService.list());
    }

    @PostMapping
    public Result<Void> add(@RequestBody Campus campus) {
        campusService.add(campus);
        return Result.success();
    }
}
