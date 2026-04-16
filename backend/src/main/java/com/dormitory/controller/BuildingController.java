package com.dormitory.controller;

import com.dormitory.common.PageResult;
import com.dormitory.common.Result;
import com.dormitory.dto.BuildingDTO;
import com.dormitory.dto.BuildingQueryDTO;
import com.dormitory.entity.Building;
import com.dormitory.service.BuildingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/building")
public class BuildingController {

    @Resource
    private BuildingService buildingService;

    @GetMapping("/page")
    public Result<PageResult<Building>> page(@Valid BuildingQueryDTO query) {
        return Result.success(buildingService.page(query));
    }

    @GetMapping("/{id}")
    public Result<Building> getById(@PathVariable Long id) {
        return Result.success(buildingService.getById(id));
    }

    @PostMapping
    public Result<Void> add(@Valid @RequestBody BuildingDTO dto) {
        buildingService.add(dto);
        return Result.success();
    }

    @PutMapping
    public Result<Void> update(@Valid @RequestBody BuildingDTO dto) {
        buildingService.update(dto);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        buildingService.delete(id);
        return Result.success();
    }

    @DeleteMapping("/batch")
    public Result<Void> batchDelete(@RequestBody List<Long> ids) {
        buildingService.batchDelete(ids);
        return Result.success();
    }

    @PostMapping("/import")
    public Result<List<String>> importBuildings(@RequestParam(value = "file", required = true) MultipartFile file) {
        List<String> errors = buildingService.importBuildings(file);
        if (errors.isEmpty()) {
            return Result.success("导入成功", errors);
        }
        return Result.success("数据校验不通过，一条数据不通过则整个文件导入失败，请修正后重试", errors);
    }

    @GetMapping("/export")
    public void exportBuildings(@Valid BuildingQueryDTO query,
                                @RequestParam(required = false) List<Long> ids,
                                HttpServletResponse response) {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment;filename=buildings.xlsx");
        buildingService.exportBuildings(query, ids, response);
    }

    @GetMapping("/template")
    public void downloadTemplate(HttpServletResponse response) {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment;filename=building_template.xlsx");
        buildingService.downloadTemplate(response);
    }

    @GetMapping("/list")
    public Result<List<Building>> list(@RequestParam(required = false) Long campusId,
                                       @RequestParam(required = false) Integer buildingType) {
        return Result.success(buildingService.list(campusId, buildingType));
    }
}
