package com.dormitory.service;

import com.dormitory.entity.ClassInfo;
import com.dormitory.entity.Department;
import com.dormitory.entity.Major;

import java.util.List;
import java.util.Map;

public interface OrganizationService {

    List<Department> getDepartments();

    List<Major> getMajors(Long departmentId);

    List<ClassInfo> getClasses(Long majorId, String grade);

    List<String> getGrades();

    List<Map<String, Object>> getTree();

    /**
     * 获取组织区域树：校区 -> 楼栋 -> 寝室
     * 楼栋添加、寝室添加后数据已在DB中，此树自动包含最新数据
     */
    List<Map<String, Object>> getAreaTree();
}
