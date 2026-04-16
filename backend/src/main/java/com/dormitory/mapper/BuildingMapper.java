package com.dormitory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dormitory.dto.BuildingQueryDTO;
import com.dormitory.entity.Building;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface BuildingMapper extends BaseMapper<Building> {
    IPage<Building> selectBuildingPage(Page<Building> page, @Param("query") BuildingQueryDTO query);

    Building selectBuildingDetail(@Param("id") Long id);

    List<Building> selectBuildingList(@Param("campusId") Long campusId, @Param("buildingType") Integer buildingType);

    List<Building> selectBuildingForExport(@Param("query") BuildingQueryDTO query, @Param("ids") List<Long> ids);
}
