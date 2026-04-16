package com.dormitory.service;

import com.dormitory.common.PageResult;
import com.dormitory.dto.RoomBatchDTO;
import com.dormitory.dto.RoomDTO;
import com.dormitory.dto.RoomQueryDTO;
import com.dormitory.entity.Room;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

public interface RoomService {

    PageResult<Room> page(RoomQueryDTO query);

    Room getById(Long id);

    void add(RoomDTO dto);

    void batchAdd(RoomBatchDTO dto);

    void update(RoomDTO dto);

    void delete(Long id);

    void batchDelete(List<Long> ids);

    List<String> importRooms(MultipartFile file);

    void exportRooms(RoomQueryDTO query, List<Long> ids, HttpServletResponse response);

    void downloadTemplate(HttpServletResponse response);
}
