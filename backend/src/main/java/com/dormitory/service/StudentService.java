package com.dormitory.service;

import com.dormitory.common.PageResult;
import com.dormitory.dto.ImportResultDTO;
import com.dormitory.dto.StudentDTO;
import com.dormitory.entity.Student;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

public interface StudentService {

    PageResult<Student> page(Integer current, Integer size, Long campusId,
                             Long departmentId, Long majorId, String grade,
                             Long classId, Integer gender, String name, String studentNo);

    Student getById(Long id);

    void add(StudentDTO dto);

    void update(StudentDTO dto);

    List<Student> getUnallocated(Long campusId, Long departmentId, Long majorId,
                                 String grade, Long classId);

    ImportResultDTO importStudents(MultipartFile file);

    void exportStudents(Long campusId, Long departmentId, Long majorId, String grade,
                        Long classId, Integer gender, String name, String studentNo,
                        List<Long> ids, HttpServletResponse response);

    void downloadTemplate(HttpServletResponse response);
}
