package com.dormitory.controller;

import com.dormitory.common.PageResult;
import com.dormitory.common.Result;
import com.dormitory.dto.RoomBatchDTO;
import com.dormitory.dto.RoomDTO;
import com.dormitory.dto.RoomQueryDTO;
import com.dormitory.entity.Room;
import com.dormitory.service.RoomService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/room")
public class RoomController {

    @Resource
    private RoomService roomService;

    @GetMapping("/page")
    public Result<PageResult<Room>> page(@Valid RoomQueryDTO query) {
        return Result.success(roomService.page(query));
    }

    @GetMapping("/{id}")
    public Result<Room> getById(@PathVariable Long id) {
        return Result.success(roomService.getById(id));
    }

    @PostMapping
    public Result<Void> add(@Valid @RequestBody RoomDTO dto) {
        roomService.add(dto);
        return Result.success();
    }

    @PostMapping("/batch")
    public Result<Void> batchAdd(@Valid @RequestBody RoomBatchDTO dto) {
        roomService.batchAdd(dto);
        return Result.success();
    }

    @PutMapping
    public Result<Void> update(@Valid @RequestBody RoomDTO dto) {
        roomService.update(dto);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        roomService.delete(id);
        return Result.success();
    }

    @DeleteMapping("/batch")
    public Result<Void> batchDelete(@RequestBody List<Long> ids) {
        roomService.batchDelete(ids);
        return Result.success();
    }

    @PostMapping("/import")
    public Result<List<String>> importRooms(@RequestParam(value = "file", required = true) MultipartFile file) {
        List<String> errors = roomService.importRooms(file);
        if (errors.isEmpty()) {
            return Result.success("导入成功", errors);
        }
        return Result.success("数据校验不通过，一条数据不通过则整个文件导入失败，请修正后重试", errors);
    }

    @GetMapping("/export")
    public void exportRooms(@Valid RoomQueryDTO query,
                            @RequestParam(required = false) List<Long> ids,
                            HttpServletResponse response) {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment;filename=rooms.xlsx");
        roomService.exportRooms(query, ids, response);
    }

    @GetMapping("/template")
    public void downloadTemplate(HttpServletResponse response) {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment;filename=room_template.xlsx");
        roomService.downloadTemplate(response);
    }
}
