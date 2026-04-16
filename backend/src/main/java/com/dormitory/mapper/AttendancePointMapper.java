package com.dormitory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dormitory.entity.AttendancePoint;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AttendancePointMapper extends BaseMapper<AttendancePoint> {
    IPage<AttendancePoint> selectPointPage(Page<AttendancePoint> page,
                                           @Param("pointName") String pointName,
                                           @Param("buildingId") Long buildingId,
                                           @Param("status") Integer status);
}
