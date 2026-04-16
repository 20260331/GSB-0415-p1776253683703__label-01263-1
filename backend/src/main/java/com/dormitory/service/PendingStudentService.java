package com.dormitory.service;

import com.dormitory.common.PageResult;
import com.dormitory.entity.Student;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Map;

public interface PendingStudentService {

    PageResult<Student> page(Integer current, Integer size, Long campusId,
                             Long departmentId, Long majorId, String grade,
                             Long classId, Integer gender, String name, String studentNo);

    Map<String, Long> getStats(Long campusId);

    void importAll();

    void addByCondition(Long departmentId, Long majorId, String grade, Long classId);

    void addByIds(List<Long> studentIds);

    List<String> importFromFile(MultipartFile file);

    void export(Long campusId, Long departmentId, Long majorId, String grade,
                Long classId, Integer gender, String name, String studentNo,
                HttpServletResponse response);

    void downloadTemplate(HttpServletResponse response);

    void delete(Long id);

    void batchDelete(List<Long> ids);
}
