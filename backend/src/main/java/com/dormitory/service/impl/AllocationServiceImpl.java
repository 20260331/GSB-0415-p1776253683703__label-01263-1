package com.dormitory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dormitory.common.PageResult;
import com.dormitory.dto.AllocationDTO;
import com.dormitory.dto.AvailableBedVO;
import com.dormitory.entity.*;
import com.dormitory.exception.BusinessException;
import com.dormitory.mapper.*;
import com.dormitory.service.AllocationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AllocationServiceImpl implements AllocationService {

    @Resource
    private StudentMapper studentMapper;

    @Resource
    private BedMapper bedMapper;

    @Resource
    private RoomMapper roomMapper;

    @Resource
    private PendingStudentMapper pendingStudentMapper;

    @Override
    public PageResult<Student> studentPage(Integer current, Integer size, Long campusId,
                                           Long departmentId, Long majorId, String grade,
                                           Long classId, Integer gender, String name, String studentNo) {
        Page<Student> pageParam = new Page<>(current, size);
        IPage<Student> page = studentMapper.selectStudentPage(pageParam, campusId, departmentId, majorId,
                grade, classId, gender, name, studentNo);
        return new PageResult<>(page.getRecords(), page.getTotal(), page.getSize(), page.getCurrent());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assign(AllocationDTO dto) {
        Student student = studentMapper.selectById(dto.getStudentId());
        if (student == null) {
            throw new BusinessException("学生不存在");
        }
        if (student.getBedId() != null) {
            throw new BusinessException("该学生已分配床位");
        }

        Bed bed = bedMapper.selectById(dto.getBedId());
        if (bed == null) {
            throw new BusinessException("床位不存在");
        }
        if (bed.getStatus() != null && bed.getStatus() == 1) {
            throw new BusinessException("该床位已被占用");
        }

        bed.setStatus(1);
        bedMapper.updateById(bed);

        student.setBedId(dto.getBedId());
        studentMapper.updateById(student);

        pendingStudentMapper.delete(
                new LambdaQueryWrapper<PendingStudent>()
                        .eq(PendingStudent::getStudentId, dto.getStudentId()));

        log.info("分配床位: studentId={}, bedId={}", dto.getStudentId(), dto.getBedId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transfer(Long studentId, Long newBedId) {
        Student student = studentMapper.selectById(studentId);
        if (student == null) {
            throw new BusinessException("学生不存在");
        }

        if (student.getBedId() == null) {
            throw new BusinessException("该学生当前未分配床位");
        }
        if (student.getBedId().equals(newBedId)) {
            throw new BusinessException("目标床位不能与当前床位相同");
        }

        Bed newBed = bedMapper.selectById(newBedId);
        if (newBed == null) {
            throw new BusinessException("目标床位不存在");
        }
        if (newBed.getStatus() != null && newBed.getStatus() == 1) {
            throw new BusinessException("目标床位已被占用");
        }

        Long oldBedId = student.getBedId();
        Bed oldBed = bedMapper.selectById(oldBedId);
        if (oldBed != null) {
            oldBed.setStatus(0);
            bedMapper.updateById(oldBed);
        }

        newBed.setStatus(1);
        bedMapper.updateById(newBed);

        student.setBedId(newBedId);
        studentMapper.updateById(student);

        log.info("调换床位: studentId={}, newBedId={}", studentId, newBedId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void checkout(Long studentId) {
        Student student = studentMapper.selectById(studentId);
        if (student == null) {
            throw new BusinessException("学生不存在");
        }
        if (student.getBedId() == null) {
            throw new BusinessException("该学生未分配床位");
        }

        Bed bed = bedMapper.selectById(student.getBedId());
        if (bed != null) {
            bed.setStatus(0);
            bedMapper.updateById(bed);
        }

        // 必须用 UpdateWrapper 显式置空 bed_id，否则 updateById 会跳过 null 字段
        studentMapper.update(null, new LambdaUpdateWrapper<Student>()
                .set(Student::getBedId, null)
                .eq(Student::getId, studentId));

        log.info("退宿: studentId={}", studentId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void autoAssign(Long campusId) {
        List<PendingStudent> pendingList = pendingStudentMapper.selectList(
                new LambdaQueryWrapper<PendingStudent>());
        if (pendingList.isEmpty()) {
            throw new BusinessException("没有待分配的学生");
        }

        int assignedCount = 0;
        for (PendingStudent pending : pendingList) {
            Student student = studentMapper.selectById(pending.getStudentId());
            if (student == null || student.getBedId() != null) {
                continue;
            }

            Integer roomType = (student.getGender() != null && student.getGender() == 2) ? 2 : 1;

            List<Room> availableRooms = roomMapper.selectAvailableRooms(campusId, roomType);
            boolean assigned = false;
            for (Room room : availableRooms) {
                List<Bed> beds = bedMapper.selectList(
                        new LambdaQueryWrapper<Bed>()
                                .eq(Bed::getRoomId, room.getId())
                                .eq(Bed::getStatus, 0));
                if (!beds.isEmpty()) {
                    Bed bed = beds.get(0);
                    bed.setStatus(1);
                    bedMapper.updateById(bed);

                    student.setBedId(bed.getId());
                    if (campusId != null) {
                        student.setCampusId(campusId);
                    }
                    studentMapper.updateById(student);

                    pendingStudentMapper.deleteById(pending.getId());
                    assignedCount++;
                    assigned = true;
                    break;
                }
            }
            if (!assigned) {
                log.warn("学生 {} 无可用床位", student.getStudentNo());
            }
        }

        log.info("自动分配完成: 共分配 {} 人", assignedCount);
    }

    @Override
    public List<Room> getAvailableRooms(Long campusId, Integer roomType) {
        List<Room> rooms = roomMapper.selectAvailableRooms(campusId, roomType);
        for (Room room : rooms) {
            List<Bed> beds = bedMapper.selectList(
                    new LambdaQueryWrapper<Bed>()
                            .eq(Bed::getRoomId, room.getId())
                            .eq(Bed::getStatus, 0));
            List<AvailableBedVO> availableBeds = beds.stream()
                    .map(b -> AvailableBedVO.from(b.getId(), b.getBedNumber()))
                    .collect(Collectors.toList());
            room.setAvailableBeds(availableBeds);
        }
        return rooms;
    }

    @Override
    public java.util.Map<String, Long> getRoomMatchStats(Long campusId) {
        java.util.Map<String, Long> stats = new java.util.LinkedHashMap<>();
        stats.put("malePending", 0L);
        stats.put("femalePending", 0L);
        stats.put("maleBeds", 0L);
        stats.put("femaleBeds", 0L);

        List<PendingStudent> pendingList = pendingStudentMapper.selectList(
                new LambdaQueryWrapper<PendingStudent>());
        for (PendingStudent ps : pendingList) {
            Student s = studentMapper.selectById(ps.getStudentId());
            if (s == null || s.getBedId() != null) continue;
            if (campusId != null && !campusId.equals(s.getCampusId())) continue;
            if (s.getGender() != null && s.getGender() == 2) {
                stats.merge("femalePending", 1L, Long::sum);
            } else {
                stats.merge("malePending", 1L, Long::sum);
            }
        }

        List<Room> maleRooms = roomMapper.selectAvailableRooms(campusId, 1);
        List<Room> femaleRooms = roomMapper.selectAvailableRooms(campusId, 2);
        for (Room r : maleRooms) {
            long cnt = bedMapper.selectCount(
                    new LambdaQueryWrapper<Bed>().eq(Bed::getRoomId, r.getId()).eq(Bed::getStatus, 0));
            stats.merge("maleBeds", cnt, Long::sum);
        }
        for (Room r : femaleRooms) {
            long cnt = bedMapper.selectCount(
                    new LambdaQueryWrapper<Bed>().eq(Bed::getRoomId, r.getId()).eq(Bed::getStatus, 0));
            stats.merge("femaleBeds", cnt, Long::sum);
        }
        return stats;
    }
}
