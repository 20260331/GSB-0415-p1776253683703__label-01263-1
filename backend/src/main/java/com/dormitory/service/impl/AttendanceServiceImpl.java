package com.dormitory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dormitory.dto.FaceCheckDTO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dormitory.common.PageResult;
import com.dormitory.dto.AttendancePointDTO;
import com.dormitory.dto.AttendanceRuleDTO;
import com.dormitory.entity.AttendancePoint;
import com.dormitory.entity.AttendanceRecord;
import com.dormitory.entity.AttendanceRule;
import com.dormitory.entity.Student;
import com.dormitory.exception.BusinessException;
import com.dormitory.mapper.AttendancePointMapper;
import com.dormitory.mapper.AttendanceRecordMapper;
import com.dormitory.mapper.AttendanceRuleMapper;
import com.dormitory.mapper.StudentMapper;
import com.dormitory.service.AttendanceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

@Slf4j
@Service
public class AttendanceServiceImpl implements AttendanceService {

    @Resource
    private AttendanceRuleMapper attendanceRuleMapper;

    @Resource
    private AttendancePointMapper attendancePointMapper;

    @Resource
    private AttendanceRecordMapper attendanceRecordMapper;

    @Resource
    private StudentMapper studentMapper;

    @Override
    public PageResult<AttendanceRule> rulePage(Integer current, Integer size,
                                               String ruleName, Integer status) {
        Page<AttendanceRule> page = new Page<>(current, size);
        LambdaQueryWrapper<AttendanceRule> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(ruleName)) {
            wrapper.like(AttendanceRule::getRuleName, ruleName);
        }
        if (status != null) {
            wrapper.eq(AttendanceRule::getStatus, status);
        }
        wrapper.orderByDesc(AttendanceRule::getCreateTime);
        page = attendanceRuleMapper.selectPage(page, wrapper);
        return new PageResult<>(page.getRecords(), page.getTotal(), page.getSize(), page.getCurrent());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addRule(AttendanceRuleDTO dto) {
        LocalTime start = LocalTime.parse(dto.getCheckInStart());
        LocalTime end = LocalTime.parse(dto.getCheckInEnd());
        if (!end.isAfter(start)) {
            throw new BusinessException("签到结束时间必须大于开始时间");
        }
        Long count = attendanceRuleMapper.selectCount(
                new LambdaQueryWrapper<AttendanceRule>()
                        .eq(AttendanceRule::getRuleName, dto.getRuleName()));
        if (count > 0) {
            throw new BusinessException("规则名称已存在");
        }

        AttendanceRule rule = new AttendanceRule();
        rule.setRuleName(dto.getRuleName());
        rule.setRuleType(dto.getRuleType());
        rule.setCheckInStart(LocalTime.parse(dto.getCheckInStart()));
        rule.setCheckInEnd(LocalTime.parse(dto.getCheckInEnd()));
        rule.setLateMinutes(dto.getLateMinutes());
        rule.setStatus(dto.getStatus());
        rule.setDescription(dto.getDescription());
        attendanceRuleMapper.insert(rule);
        log.info("新增考勤规则: {}", rule.getRuleName());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateRule(AttendanceRuleDTO dto) {
        if (dto.getId() == null) {
            throw new BusinessException("规则ID不能为空");
        }
        AttendanceRule existing = attendanceRuleMapper.selectById(dto.getId());
        if (existing == null) {
            throw new BusinessException("考勤规则不存在");
        }

        Long count = attendanceRuleMapper.selectCount(
                new LambdaQueryWrapper<AttendanceRule>()
                        .eq(AttendanceRule::getRuleName, dto.getRuleName())
                        .ne(AttendanceRule::getId, dto.getId()));
        if (count > 0) {
            throw new BusinessException("规则名称已存在");
        }
        LocalTime start = LocalTime.parse(dto.getCheckInStart());
        LocalTime end = LocalTime.parse(dto.getCheckInEnd());
        if (!end.isAfter(start)) {
            throw new BusinessException("签到结束时间必须大于开始时间");
        }

        existing.setRuleName(dto.getRuleName());
        existing.setRuleType(dto.getRuleType());
        existing.setCheckInStart(LocalTime.parse(dto.getCheckInStart()));
        existing.setCheckInEnd(LocalTime.parse(dto.getCheckInEnd()));
        existing.setLateMinutes(dto.getLateMinutes());
        existing.setStatus(dto.getStatus());
        existing.setDescription(dto.getDescription());
        attendanceRuleMapper.updateById(existing);
        log.info("更新考勤规则: id={}", dto.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateRuleStatus(Long id, Integer status) {
        AttendanceRule existing = attendanceRuleMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException("考勤规则不存在");
        }
        existing.setStatus(status);
        attendanceRuleMapper.updateById(existing);
        log.info("更新考勤规则状态: id={}, status={}", id, status);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRule(Long id) {
        AttendanceRule rule = attendanceRuleMapper.selectById(id);
        if (rule == null) {
            throw new BusinessException("考勤规则不存在");
        }
        Long pointCount = attendancePointMapper.selectCount(
                new LambdaQueryWrapper<AttendancePoint>()
                        .eq(AttendancePoint::getRuleId, id));
        if (pointCount > 0) {
            throw new BusinessException("该规则已被考勤点引用，无法删除");
        }
        attendanceRuleMapper.deleteById(id);
        log.info("删除考勤规则: id={}", id);
    }

    @Override
    public PageResult<AttendancePoint> pointPage(Integer current, Integer size,
                                                  String pointName, Long buildingId,
                                                  Integer status) {
        Page<AttendancePoint> pageParam = new Page<>(current, size);
        IPage<AttendancePoint> page = attendancePointMapper.selectPointPage(pageParam, pointName, buildingId, status);
        return new PageResult<>(page.getRecords(), page.getTotal(), page.getSize(), page.getCurrent());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addPoint(AttendancePointDTO dto) {
        Long count = attendancePointMapper.selectCount(
                new LambdaQueryWrapper<AttendancePoint>()
                        .eq(AttendancePoint::getPointCode, dto.getPointCode()));
        if (count > 0) {
            throw new BusinessException("考勤点编号已存在");
        }

        AttendancePoint point = new AttendancePoint();
        point.setPointName(dto.getPointName());
        point.setPointCode(dto.getPointCode());
        point.setLocation(dto.getLocation());
        point.setBuildingId(dto.getBuildingId());
        point.setRuleId(dto.getRuleId());
        point.setDeviceSn(dto.getDeviceSn());
        point.setStatus(dto.getStatus());
        point.setDescription(dto.getDescription());
        attendancePointMapper.insert(point);
        log.info("新增考勤点: {}", point.getPointName());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePoint(AttendancePointDTO dto) {
        if (dto.getId() == null) {
            throw new BusinessException("考勤点ID不能为空");
        }
        AttendancePoint existing = attendancePointMapper.selectById(dto.getId());
        if (existing == null) {
            throw new BusinessException("考勤点不存在");
        }

        Long count = attendancePointMapper.selectCount(
                new LambdaQueryWrapper<AttendancePoint>()
                        .eq(AttendancePoint::getPointCode, dto.getPointCode())
                        .ne(AttendancePoint::getId, dto.getId()));
        if (count > 0) {
            throw new BusinessException("考勤点编号已存在");
        }

        existing.setPointName(dto.getPointName());
        existing.setPointCode(dto.getPointCode());
        existing.setLocation(dto.getLocation());
        existing.setBuildingId(dto.getBuildingId());
        existing.setRuleId(dto.getRuleId());
        existing.setDeviceSn(dto.getDeviceSn());
        existing.setStatus(dto.getStatus());
        existing.setDescription(dto.getDescription());
        attendancePointMapper.updateById(existing);
        log.info("更新考勤点: id={}", dto.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePointStatus(Long id, Integer status) {
        AttendancePoint existing = attendancePointMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException("考勤点不存在");
        }
        existing.setStatus(status);
        attendancePointMapper.updateById(existing);
        log.info("更新考勤点状态: id={}, status={}", id, status);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePoint(Long id) {
        AttendancePoint point = attendancePointMapper.selectById(id);
        if (point == null) {
            throw new BusinessException("考勤点不存在");
        }
        attendancePointMapper.deleteById(id);
        log.info("删除考勤点: id={}", id);
    }

    @Override
    public PageResult<AttendanceRecord> recordPage(Integer current, Integer size,
                                                    String studentNo, String studentName,
                                                    Long pointId, Integer status,
                                                    String startDate, String endDate) {
        Page<AttendanceRecord> pageParam = new Page<>(current, size);
        IPage<AttendanceRecord> page = attendanceRecordMapper.selectRecordPage(pageParam, studentNo, studentName,
                pointId, status, startDate, endDate);
        return new PageResult<>(page.getRecords(), page.getTotal(), page.getSize(), page.getCurrent());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void faceCheck(FaceCheckDTO dto) {
        Student student = studentMapper.selectOne(
                new LambdaQueryWrapper<Student>().eq(Student::getStudentNo, dto.getStudentNo()));
        if (student == null) {
            throw new BusinessException("学号不存在");
        }
        Long studentId = student.getId();
        Long pointId = dto.getPointId();
        String faceImageUrl = dto.getFaceImageUrl() != null ? dto.getFaceImageUrl() : "";

        AttendancePoint point = attendancePointMapper.selectById(pointId);
        if (point == null) {
            throw new BusinessException("考勤点不存在");
        }
        if (point.getStatus() != null && point.getStatus() == 0) {
            throw new BusinessException("考勤点已停用");
        }

        LocalDateTime now = LocalDateTime.now();
        LocalTime currentTime = now.toLocalTime();
        int checkStatus = 1; // 1=normal by default

        if (point.getRuleId() != null) {
            AttendanceRule rule = attendanceRuleMapper.selectById(point.getRuleId());
            if (rule != null && rule.getStatus() == 1) {
                if (currentTime.isAfter(rule.getCheckInEnd())) {
                    checkStatus = 3; // absent / missed
                } else if (rule.getLateMinutes() != null) {
                    LocalTime lateThreshold = rule.getCheckInStart()
                            .plusMinutes(rule.getLateMinutes());
                    if (currentTime.isAfter(lateThreshold)) {
                        checkStatus = 2; // late
                    }
                }
            }
        }

        AttendanceRecord record = new AttendanceRecord();
        record.setStudentId(studentId);
        record.setPointId(pointId);
        record.setCheckTime(now);
        record.setCheckType(1);
        record.setStatus(checkStatus);
        record.setFaceImageUrl(faceImageUrl);
        attendanceRecordMapper.insert(record);

        log.info("人脸考勤: studentId={}, pointId={}, status={}", studentId, pointId, checkStatus);
    }
}
