package com.dormitory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dormitory.entity.Student;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface StudentMapper extends BaseMapper<Student> {

    /** 查询学生表中所有不重复的年级（用于年级下拉选项） */
    List<String> selectDistinctGrades();
    IPage<Student> selectStudentPage(Page<Student> page,
                                     @Param("campusId") Long campusId,
                                     @Param("departmentId") Long departmentId,
                                     @Param("majorId") Long majorId,
                                     @Param("grade") String grade,
                                     @Param("classId") Long classId,
                                     @Param("gender") Integer gender,
                                     @Param("name") String name,
                                     @Param("studentNo") String studentNo);

    Student selectStudentDetail(@Param("id") Long id);

    List<Student> selectUnallocatedStudents(@Param("campusId") Long campusId,
                                            @Param("departmentId") Long departmentId,
                                            @Param("majorId") Long majorId,
                                            @Param("grade") String grade,
                                            @Param("classId") Long classId);

    IPage<Student> selectPendingStudentPage(Page<Student> page,
                                            @Param("campusId") Long campusId,
                                            @Param("departmentId") Long departmentId,
                                            @Param("majorId") Long majorId,
                                            @Param("grade") String grade,
                                            @Param("classId") Long classId,
                                            @Param("gender") Integer gender,
                                            @Param("name") String name,
                                            @Param("studentNo") String studentNo);

    List<Student> selectStudentForExport(@Param("campusId") Long campusId,
                                         @Param("departmentId") Long departmentId,
                                         @Param("majorId") Long majorId,
                                         @Param("grade") String grade,
                                         @Param("classId") Long classId,
                                         @Param("gender") Integer gender,
                                         @Param("name") String name,
                                         @Param("studentNo") String studentNo,
                                         @Param("ids") List<Long> ids);
}
