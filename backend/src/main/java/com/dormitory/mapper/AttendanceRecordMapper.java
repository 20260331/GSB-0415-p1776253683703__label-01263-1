package com.dormitory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dormitory.entity.AttendanceRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AttendanceRecordMapper extends BaseMapper<AttendanceRecord> {
    IPage<AttendanceRecord> selectRecordPage(Page<AttendanceRecord> page,
                                              @Param("studentNo") String studentNo,
                                              @Param("studentName") String studentName,
                                              @Param("pointId") Long pointId,
                                              @Param("status") Integer status,
                                              @Param("startDate") String startDate,
                                              @Param("endDate") String endDate);
}
