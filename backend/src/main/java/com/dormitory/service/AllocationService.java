package com.dormitory.service;

import com.dormitory.common.PageResult;
import com.dormitory.dto.AllocationDTO;
import com.dormitory.entity.Room;
import com.dormitory.entity.Student;

import java.util.List;
import java.util.Map;

public interface AllocationService {

    PageResult<Student> studentPage(Integer current, Integer size, Long campusId,
                                    Long departmentId, Long majorId, String grade,
                                    Long classId, Integer gender, String name, String studentNo);

    void assign(AllocationDTO dto);

    void transfer(Long studentId, Long newBedId);

    void checkout(Long studentId);

    void autoAssign(Long campusId);

    List<Room> getAvailableRooms(Long campusId, Integer roomType);

    /** 可用房间管理：获取待分配人数与可用床位数量（男/女），用于床位与人员数量匹配展示 */
    Map<String, Long> getRoomMatchStats(Long campusId);
}
