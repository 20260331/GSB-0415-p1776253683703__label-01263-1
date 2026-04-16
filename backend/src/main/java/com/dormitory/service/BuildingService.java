package com.dormitory.service;

import com.dormitory.common.PageResult;
import com.dormitory.dto.BuildingDTO;
import com.dormitory.dto.BuildingQueryDTO;
import com.dormitory.entity.Building;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

public interface BuildingService {

    PageResult<Building> page(BuildingQueryDTO query);

    Building getById(Long id);

    void add(BuildingDTO dto);

    void update(BuildingDTO dto);

    void delete(Long id);

    void batchDelete(List<Long> ids);

    List<String> importBuildings(MultipartFile file);

    void exportBuildings(BuildingQueryDTO query, List<Long> ids, HttpServletResponse response);

    void downloadTemplate(HttpServletResponse response);

    List<Building> list(Long campusId, Integer buildingType);
}
