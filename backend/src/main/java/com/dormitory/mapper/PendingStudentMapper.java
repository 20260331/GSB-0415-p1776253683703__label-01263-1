package com.dormitory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dormitory.entity.PendingStudent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PendingStudentMapper extends BaseMapper<PendingStudent> {

    /** 检查 student_id 是否已存在（含逻辑删除记录，用于导入前校验唯一约束） */
    long countByStudentIdIgnoreDeleted(@Param("studentId") Long studentId);

    /** 按 student_id 查询（含逻辑删除），用于判断是新增还是恢复 */
    PendingStudent selectByStudentIdIgnoreDeleted(@Param("studentId") Long studentId);

    /** 恢复已逻辑删除的记录（将 deleted 置为 0） */
    int restoreByStudentId(@Param("studentId") Long studentId);
}
