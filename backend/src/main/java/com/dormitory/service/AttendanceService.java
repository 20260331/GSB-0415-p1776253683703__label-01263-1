package com.dormitory.service;

import com.dormitory.common.PageResult;
import com.dormitory.dto.AttendancePointDTO;
import com.dormitory.dto.AttendanceRuleDTO;
import com.dormitory.dto.FaceCheckDTO;
import com.dormitory.entity.AttendancePoint;
import com.dormitory.entity.AttendanceRecord;
import com.dormitory.entity.AttendanceRule;

public interface AttendanceService {

    PageResult<AttendanceRule> rulePage(Integer current, Integer size, String ruleName, Integer status);

    void addRule(AttendanceRuleDTO dto);

    void updateRule(AttendanceRuleDTO dto);

    void updateRuleStatus(Long id, Integer status);

    void deleteRule(Long id);

    PageResult<AttendancePoint> pointPage(Integer current, Integer size,
                                          String pointName, Long buildingId, Integer status);

    void addPoint(AttendancePointDTO dto);

    void updatePoint(AttendancePointDTO dto);

    void updatePointStatus(Long id, Integer status);

    void deletePoint(Long id);

    PageResult<AttendanceRecord> recordPage(Integer current, Integer size,
                                            String studentNo, String studentName,
                                            Long pointId, Integer status,
                                            String startDate, String endDate);

    void faceCheck(FaceCheckDTO dto);
}
