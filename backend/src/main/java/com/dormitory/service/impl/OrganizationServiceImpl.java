package com.dormitory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dormitory.entity.Building;
import com.dormitory.entity.Campus;
import com.dormitory.entity.ClassInfo;
import com.dormitory.entity.Department;
import com.dormitory.entity.Major;
import com.dormitory.entity.Room;
import com.dormitory.mapper.BuildingMapper;
import com.dormitory.mapper.CampusMapper;
import com.dormitory.mapper.ClassInfoMapper;
import com.dormitory.mapper.DepartmentMapper;
import com.dormitory.mapper.MajorMapper;
import com.dormitory.mapper.RoomMapper;
import com.dormitory.mapper.StudentMapper;
import com.dormitory.service.OrganizationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;
import java.time.Year;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class OrganizationServiceImpl implements OrganizationService {

    @Resource
    private DepartmentMapper departmentMapper;

    @Resource
    private MajorMapper majorMapper;

    @Resource
    private ClassInfoMapper classInfoMapper;

    @Resource
    private CampusMapper campusMapper;

    @Resource
    private BuildingMapper buildingMapper;

    @Resource
    private RoomMapper roomMapper;

    @Resource
    private StudentMapper studentMapper;

    @Override
    public List<Department> getDepartments() {
        return departmentMapper.selectList(
                new LambdaQueryWrapper<Department>().orderByAsc(Department::getId));
    }

    @Override
    public List<Major> getMajors(Long departmentId) {
        LambdaQueryWrapper<Major> wrapper = new LambdaQueryWrapper<>();
        if (departmentId != null) {
            wrapper.eq(Major::getDepartmentId, departmentId);
        }
        wrapper.orderByAsc(Major::getId);
        return majorMapper.selectList(wrapper);
    }

    @Override
    public List<ClassInfo> getClasses(Long majorId, String grade) {
        LambdaQueryWrapper<ClassInfo> wrapper = new LambdaQueryWrapper<>();
        if (majorId != null) {
            wrapper.eq(ClassInfo::getMajorId, majorId);
        }
        if (StringUtils.hasText(grade)) {
            wrapper.eq(ClassInfo::getGrade, grade);
        }
        wrapper.orderByAsc(ClassInfo::getId);
        return classInfoMapper.selectList(wrapper);
    }

    @Override
    public List<String> getGrades() {
        Set<String> grades = new TreeSet<>();
        // 1. 从班级表获取年级（班级有年级）
        List<ClassInfo> classGrades = classInfoMapper.selectList(
                new LambdaQueryWrapper<ClassInfo>().select(ClassInfo::getGrade).groupBy(ClassInfo::getGrade));
        classGrades.stream().map(ClassInfo::getGrade).filter(Objects::nonNull).forEach(grades::add);
        // 2. 从学生表获取年级（学生可能已有年级但班级尚未创建）
        List<String> studentGrades = studentMapper.selectDistinctGrades();
        if (studentGrades != null) grades.addAll(studentGrades);
        // 3. 补充默认年级范围（当前年份前后若干年，便于新增未来年级学生）
        int currentYear = Year.now().getValue();
        for (int y = currentYear - 5; y <= currentYear + 3; y++) {
            grades.add(String.valueOf(y));
        }
        return new ArrayList<>(grades);
    }

    @Override
    public List<Map<String, Object>> getTree() {
        List<Map<String, Object>> tree = new ArrayList<>();
        // 1. 组织架构：院系 -> 专业 -> 班级
        List<Department> departments = departmentMapper.selectList(
                new LambdaQueryWrapper<Department>().orderByAsc(Department::getId));
        List<Major> allMajors = majorMapper.selectList(
                new LambdaQueryWrapper<Major>().orderByAsc(Major::getId));
        List<ClassInfo> allClasses = classInfoMapper.selectList(
                new LambdaQueryWrapper<ClassInfo>().orderByAsc(ClassInfo::getId));

        for (Department dept : departments) {
            Map<String, Object> deptNode = new LinkedHashMap<>();
            deptNode.put("id", dept.getId());
            deptNode.put("label", dept.getDeptName());
            deptNode.put("name", dept.getDeptName());
            deptNode.put("type", "department");

            List<Map<String, Object>> majorNodes = new ArrayList<>();
            for (Major major : allMajors) {
                if (dept.getId().equals(major.getDepartmentId())) {
                    Map<String, Object> majorNode = new LinkedHashMap<>();
                    majorNode.put("id", major.getId());
                    majorNode.put("label", major.getMajorName());
                    majorNode.put("name", major.getMajorName());
                    majorNode.put("type", "major");

                    List<Map<String, Object>> classNodes = new ArrayList<>();
                    for (ClassInfo cls : allClasses) {
                        if (major.getId().equals(cls.getMajorId())) {
                            Map<String, Object> classNode = new LinkedHashMap<>();
                            classNode.put("id", cls.getId());
                            classNode.put("label", cls.getClassName());
                            classNode.put("name", cls.getClassName());
                            classNode.put("type", "class");
                            classNode.put("grade", cls.getGrade());
                            classNodes.add(classNode);
                        }
                    }
                    majorNode.put("children", classNodes);
                    majorNodes.add(majorNode);
                }
            }
            deptNode.put("children", majorNodes);
            tree.add(deptNode);
        }

        // 2. 组织区域：校区 -> 楼栋(宿舍楼) -> 寝室（楼栋/寝室添加后数据在DB中，树自动包含最新数据）
        List<Campus> campuses = campusMapper.selectList(
                new LambdaQueryWrapper<Campus>().orderByAsc(Campus::getId));
        List<Building> buildings = buildingMapper.selectList(
                new LambdaQueryWrapper<Building>().orderByAsc(Building::getBuildingCode));
        List<Room> rooms = roomMapper.selectList(
                new LambdaQueryWrapper<Room>().orderByAsc(Room::getRoomCode));

        for (Campus campus : campuses) {
            Map<String, Object> campusNode = new LinkedHashMap<>();
            campusNode.put("id", "campus_" + campus.getId());
            campusNode.put("label", campus.getCampusName());
            campusNode.put("name", campus.getCampusName());
            campusNode.put("type", "campus");
            campusNode.put("campusId", campus.getId());

            List<Map<String, Object>> buildingNodes = new ArrayList<>();
            for (Building building : buildings) {
                if (!campus.getId().equals(building.getCampusId())) {
                    continue;
                }
                Map<String, Object> buildingNode = new LinkedHashMap<>();
                buildingNode.put("id", "building_" + building.getId());
                String buildingLabel = building.getBuildingName() + (building.getBuildingType() != null && building.getBuildingType() == 2 ? " (宿舍楼)" : " (教学楼)");
                buildingNode.put("label", buildingLabel);
                buildingNode.put("name", buildingLabel);
                buildingNode.put("type", "building");
                buildingNode.put("buildingId", building.getId());
                buildingNode.put("buildingType", building.getBuildingType());
                buildingNode.put("campusId", building.getCampusId());

                List<Map<String, Object>> roomNodes = new ArrayList<>();
                if (building.getBuildingType() != null && building.getBuildingType() == 2) {
                    for (Room room : rooms) {
                        if (building.getId().equals(room.getBuildingId())) {
                            Map<String, Object> roomNode = new LinkedHashMap<>();
                            roomNode.put("id", "room_" + room.getId());
                            String roomLabel = room.getRoomName() + (room.getRoomType() != null && room.getRoomType() == 1 ? " (男寝)" : " (女寝)");
                            roomNode.put("label", roomLabel);
                            roomNode.put("name", roomLabel);
                            roomNode.put("type", "room");
                            roomNode.put("roomId", room.getId());
                            roomNode.put("campusId", building.getCampusId());
                            roomNodes.add(roomNode);
                        }
                    }
                }
                buildingNode.put("children", roomNodes);
                buildingNodes.add(buildingNode);
            }
            campusNode.put("children", buildingNodes);
            tree.add(campusNode);
        }
        return tree;
    }

    @Override
    public List<Map<String, Object>> getAreaTree() {
        List<Campus> campuses = campusMapper.selectList(
                new LambdaQueryWrapper<Campus>().orderByAsc(Campus::getId));
        List<Building> buildings = buildingMapper.selectList(
                new LambdaQueryWrapper<Building>().orderByAsc(Building::getBuildingCode));
        List<Room> rooms = roomMapper.selectList(
                new LambdaQueryWrapper<Room>().orderByAsc(Room::getRoomCode));

        List<Map<String, Object>> tree = new ArrayList<>();
        for (Campus campus : campuses) {
            Map<String, Object> campusNode = new LinkedHashMap<>();
            campusNode.put("id", "campus_" + campus.getId());
            campusNode.put("label", campus.getCampusName());
            campusNode.put("type", "campus");
            campusNode.put("campusId", campus.getId());

            List<Map<String, Object>> buildingNodes = new ArrayList<>();
            for (Building building : buildings) {
                if (!campus.getId().equals(building.getCampusId())) {
                    continue;
                }
                Map<String, Object> buildingNode = new LinkedHashMap<>();
                buildingNode.put("id", "building_" + building.getId());
                buildingNode.put("label", building.getBuildingName() + "(" + (building.getBuildingType() == 2 ? "宿舍楼" : "教学楼") + ")");
                buildingNode.put("type", "building");
                buildingNode.put("buildingId", building.getId());
                buildingNode.put("buildingType", building.getBuildingType());

                if (building.getBuildingType() != null && building.getBuildingType() == 2) {
                    List<Map<String, Object>> roomNodes = new ArrayList<>();
                    for (Room room : rooms) {
                        if (building.getId().equals(room.getBuildingId())) {
                            Map<String, Object> roomNode = new LinkedHashMap<>();
                            roomNode.put("id", "room_" + room.getId());
                            String rt = room.getRoomType() == 1 ? "男寝" : room.getRoomType() == 2 ? "女寝" : "混合寝";
                            roomNode.put("label", room.getRoomName() + "(" + rt + ")");
                            roomNode.put("type", "room");
                            roomNode.put("roomId", room.getId());
                            roomNodes.add(roomNode);
                        }
                    }
                    buildingNode.put("children", roomNodes);
                } else {
                    buildingNode.put("children", Collections.emptyList());
                }
                buildingNodes.add(buildingNode);
            }
            campusNode.put("children", buildingNodes);
            tree.add(campusNode);
        }
        return tree;
    }
}
