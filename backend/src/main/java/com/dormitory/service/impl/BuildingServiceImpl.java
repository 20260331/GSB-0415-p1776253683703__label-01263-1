package com.dormitory.service.impl;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.read.listener.ReadListener;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.metadata.style.WriteFont;
import com.alibaba.excel.write.style.HorizontalCellStyleStrategy;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dormitory.common.PageResult;
import com.dormitory.dto.BuildingDTO;
import com.dormitory.dto.BuildingQueryDTO;
import com.dormitory.entity.*;
import com.dormitory.exception.BusinessException;
import com.dormitory.mapper.*;
import com.dormitory.service.BuildingService;
import com.dormitory.util.ExcelDropdownHandler;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.*;

@Slf4j
@Service
public class BuildingServiceImpl implements BuildingService {

    @Resource
    private BuildingMapper buildingMapper;

    @Resource
    private CampusMapper campusMapper;

    @Resource
    private RoomMapper roomMapper;

    @Resource
    private BedMapper bedMapper;

    @Resource
    private StudentMapper studentMapper;

    @Resource
    private SysUserMapper sysUserMapper;

    @Override
    public PageResult<Building> page(BuildingQueryDTO query) {
        Page<Building> pageParam = new Page<>(query.getCurrent(), query.getSize());
        IPage<Building> page = buildingMapper.selectBuildingPage(pageParam, query);
        return new PageResult<>(page.getRecords(), page.getTotal(), page.getSize(), page.getCurrent());
    }

    @Override
    public Building getById(Long id) {
        Building building = buildingMapper.selectBuildingDetail(id);
        if (building == null) {
            throw new BusinessException("楼栋不存在");
        }
        return building;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void add(BuildingDTO dto) {
        Long count = buildingMapper.selectCount(
                new LambdaQueryWrapper<Building>().eq(Building::getBuildingCode, dto.getBuildingCode()));
        if (count > 0) {
            throw new BusinessException("楼栋编号全平台唯一，不可重复");
        }
        count = buildingMapper.selectCount(
                new LambdaQueryWrapper<Building>().eq(Building::getBuildingName, dto.getBuildingName()));
        if (count > 0) {
            throw new BusinessException("楼栋名称全平台唯一，不可重复");
        }
        if (dto.getBuildingType() == 2 && dto.getDormType() == null) {
            throw new BusinessException("宿舍楼必须指定住宿类型");
        }

        Building building = new Building();
        building.setBuildingCode(dto.getBuildingCode());
        building.setBuildingName(dto.getBuildingName());
        building.setBuildingType(dto.getBuildingType());
        building.setCampusId(dto.getCampusId());
        building.setFloorCount(dto.getFloorCount());
        building.setDormType(dto.getDormType());
        building.setManagerId(resolveManagerId(dto));
        building.setDescription(dto.getDescription());
        buildingMapper.insert(building);
        // 组织区域树由 OrganizationService.getAreaTree() 从 building 表动态加载，无需单独插入
        log.info("新增楼栋: {}", building.getBuildingName());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(BuildingDTO dto) {
        if (dto.getId() == null) {
            throw new BusinessException("楼栋ID不能为空");
        }
        Building existing = buildingMapper.selectById(dto.getId());
        if (existing == null) {
            throw new BusinessException("楼栋不存在");
        }

        Long count = buildingMapper.selectCount(
                new LambdaQueryWrapper<Building>()
                        .eq(Building::getBuildingName, dto.getBuildingName())
                        .ne(Building::getId, dto.getId()));
        if (count > 0) {
            throw new BusinessException("楼栋名称全平台唯一，不可重复");
        }

        existing.setBuildingName(dto.getBuildingName());
        existing.setDormType(dto.getDormType());
        existing.setManagerId(resolveManagerId(dto));
        existing.setDescription(dto.getDescription());
        buildingMapper.updateById(existing);
        log.info("更新楼栋: id={}, name={}", dto.getId(), dto.getBuildingName());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Building building = buildingMapper.selectById(id);
        if (building == null) {
            throw new BusinessException("楼栋不存在");
        }
        unbindStudentsInBuilding(id);
        buildingMapper.deleteById(id);
        log.info("删除楼栋: id={}", id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchDelete(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException("请选择要删除的楼栋");
        }
        for (Long id : ids) {
            unbindStudentsInBuilding(id);
        }
        buildingMapper.deleteBatchIds(ids);
        log.info("批量删除楼栋: ids={}", ids);
    }

    private void unbindStudentsInBuilding(Long buildingId) {
        List<Room> rooms = roomMapper.selectList(
                new LambdaQueryWrapper<Room>().eq(Room::getBuildingId, buildingId));
        for (Room room : rooms) {
            List<Bed> beds = bedMapper.selectList(
                    new LambdaQueryWrapper<Bed>().eq(Bed::getRoomId, room.getId()));
            for (Bed bed : beds) {
                studentMapper.update(null,
                        new LambdaUpdateWrapper<Student>()
                                .eq(Student::getBedId, bed.getId())
                                .set(Student::getBedId, null));
                bed.setStatus(0);
                bedMapper.updateById(bed);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<String> importBuildings(MultipartFile file) {
        validateFile(file);
        List<String> errors = new ArrayList<>();
        List<Building> buildings = new ArrayList<>();

        try {
            EasyExcel.read(file.getInputStream(), BuildingImportData.class, new ReadListener<BuildingImportData>() {
                private int rowIndex = 1;

                @Override
                public void invoke(BuildingImportData data, AnalysisContext context) {
                    rowIndex++;
                    if (isExampleRow(data)) {
                        return;
                    }
                    List<String> rowErrors = validateImportRow(data, rowIndex);
                    if (!rowErrors.isEmpty()) {
                        errors.addAll(rowErrors);
                        return;
                    }
                    Building building = convertImportData(data);
                    buildings.add(building);
                }

                @Override
                public void doAfterAllAnalysed(AnalysisContext context) {
                }
            }).sheet().doRead();
        } catch (IOException e) {
            throw new BusinessException("文件读取失败");
        }

        if (!errors.isEmpty()) {
            return errors;
        }

        Set<String> seenCodes = new HashSet<>();
        Set<String> seenNames = new HashSet<>();
        for (Building building : buildings) {
            Long count = buildingMapper.selectCount(
                    new LambdaQueryWrapper<Building>()
                            .eq(Building::getBuildingCode, building.getBuildingCode()));
            if (count > 0) {
                errors.add("楼栋编号 " + building.getBuildingCode() + " 全平台唯一，已存在");
                continue;
            }
            if (!seenCodes.add(building.getBuildingCode())) {
                errors.add("楼栋编号 " + building.getBuildingCode() + " 在本批导入中重复");
                continue;
            }
            count = buildingMapper.selectCount(
                    new LambdaQueryWrapper<Building>()
                            .eq(Building::getBuildingName, building.getBuildingName()));
            if (count > 0) {
                errors.add("楼栋名称 " + building.getBuildingName() + " 全平台唯一，已存在");
                continue;
            }
            if (!seenNames.add(building.getBuildingName())) {
                errors.add("楼栋名称 " + building.getBuildingName() + " 在本批导入中重复");
            }
        }

        if (!errors.isEmpty()) {
            return errors;
        }

        for (Building building : buildings) {
            buildingMapper.insert(building);
        }
        log.info("导入楼栋 {} 条", buildings.size());
        return errors;
    }

    @Override
    public void exportBuildings(BuildingQueryDTO query, List<Long> ids, HttpServletResponse response) {
        List<Building> list = buildingMapper.selectBuildingForExport(query, ids);
        List<BuildingExportData> exportData = new ArrayList<>();
        for (Building b : list) {
            BuildingExportData data = new BuildingExportData();
            data.setBuildingCode(b.getBuildingCode());
            data.setBuildingName(b.getBuildingName());
            data.setBuildingType(b.getBuildingType() == 1 ? "教学楼" : "宿舍楼");
            data.setCampusName(b.getCampusName());
            data.setFloorCount(b.getFloorCount());
            data.setDormType(getDormTypeText(b));
            data.setManagerEmployeeNo(b.getManagerEmployeeNo());
            data.setManagerName(b.getManagerName());
            data.setDescription(b.getDescription());
            exportData.add(data);
        }

        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = URLEncoder.encode("楼栋信息", "UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");

            EasyExcel.write(response.getOutputStream(), BuildingExportData.class)
                    .sheet("楼栋信息")
                    .doWrite(exportData);
        } catch (IOException e) {
            throw new BusinessException("导出失败");
        }
    }

    @Override
    public void downloadTemplate(HttpServletResponse response) {
        String campusName = "东校区";
        List<Campus> campuses = campusMapper.selectList(
                new LambdaQueryWrapper<Campus>().orderByAsc(Campus::getId));
        if (!campuses.isEmpty()) {
            campusName = campuses.get(0).getCampusName();
        }

        List<String> campusNames = new ArrayList<>();
        for (Campus c : campuses) {
            campusNames.add(c.getCampusName());
        }
        if (campusNames.isEmpty()) {
            campusNames.add("（请先在系统中添加校区）");
        }

        List<BuildingImportData> exampleRows = new ArrayList<>();
        BuildingImportData ex1 = new BuildingImportData();
        ex1.setCampusName(campusName);
        ex1.setBuildingType("教学楼");
        ex1.setBuildingCode("EXAMPLE001");
        ex1.setBuildingName("示例-教学楼");
        ex1.setFloorCount(6);
        ex1.setDormType("");
        ex1.setManagerEmployeeNo("");
        ex1.setDescription("【示例】楼栋类型填教学楼/宿舍楼；宿舍楼时宿舍类型填男/女/混合楼；宿管员学工号可选，导入前请删除本行");
        exampleRows.add(ex1);

        BuildingImportData ex2 = new BuildingImportData();
        ex2.setCampusName(campusName);
        ex2.setBuildingType("宿舍楼");
        ex2.setBuildingCode("EXAMPLE002");
        ex2.setBuildingName("示例-男生宿舍楼");
        ex2.setFloorCount(6);
        ex2.setDormType("男");
        ex2.setManagerEmployeeNo("EMP002");
        ex2.setDescription("【示例】宿舍楼时宿舍类型必填；宿管员学工号填系统内学工号，导入前请删除本行");
        exampleRows.add(ex2);

        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = URLEncoder.encode("楼栋导入模板", "UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");

            WriteCellStyle headStyle = new WriteCellStyle();
            WriteFont headFont = new WriteFont();
            headFont.setBold(true);
            headFont.setFontHeightInPoints((short) 12);
            headStyle.setWriteFont(headFont);
            headStyle.setHorizontalAlignment(HorizontalAlignment.CENTER);
            HorizontalCellStyleStrategy strategy = new HorizontalCellStyleStrategy(headStyle, new WriteCellStyle());

            ExcelWriter excelWriter = EasyExcel.write(response.getOutputStream(), BuildingImportData.class)
                    .registerWriteHandler(strategy)
                    .registerWriteHandler(new ExcelDropdownHandler(0, campusNames, 500))
                    .registerWriteHandler(new ExcelDropdownHandler(1, new String[]{"教学楼", "宿舍楼"}, 500))
                    .registerWriteHandler(new ExcelDropdownHandler(5, new String[]{"男", "女", "混合楼"}, 500))
                    .build();

            // Sheet1: 楼栋信息（导入时读取此 sheet，表头第一列必须为「所属校区」）
            WriteSheet dataSheet = EasyExcel.writerSheet(0, "楼栋信息").build();
            excelWriter.write(exampleRows, dataSheet);

            // Sheet2: 填写说明（强调第一列必须为所属校区）
            List<List<String>> instructionHead = Collections.singletonList(Collections.singletonList("填写说明"));
            List<List<String>> instructionData = Arrays.asList(
                    Collections.singletonList("楼栋导入模板填写说明"),
                    Collections.singletonList(""),
                    Collections.singletonList("【重要】第一列必须为「所属校区」，请勿修改表头顺序！"),
                    Collections.singletonList(""),
                    Collections.singletonList("表头顺序（从左到右）：所属校区、楼栋类型、楼栋编号、楼栋名称、主体层高、宿舍类型、宿管员学工号、描述"),
                    Collections.singletonList(""),
                    Collections.singletonList("楼栋类型：教学楼 或 宿舍楼"),
                    Collections.singletonList("宿舍楼时宿舍类型必填：男、女、混合楼"),
                    Collections.singletonList(""),
                    Collections.singletonList("请在上方「楼栋信息」sheet 填写数据，导入前请删除示例行")
            );
            WriteSheet instructionSheet = EasyExcel.writerSheet(1, "填写说明").head(instructionHead).build();
            excelWriter.write(instructionData, instructionSheet);

            excelWriter.finish();
        } catch (IOException e) {
            throw new BusinessException("模板下载失败");
        }
    }

    @Override
    public List<Building> list(Long campusId, Integer buildingType) {
        return buildingMapper.selectBuildingList(campusId, buildingType);
    }

    private Long resolveManagerId(BuildingDTO dto) {
        if (dto.getManagerId() != null) {
            return dto.getManagerId();
        }
        if (StringUtils.hasText(dto.getManagerEmployeeNo())) {
            SysUser manager = sysUserMapper.selectOne(
                    new LambdaQueryWrapper<SysUser>().eq(SysUser::getEmployeeNo, dto.getManagerEmployeeNo()));
            return manager != null ? manager.getId() : null;
        }
        return null;
    }

    private boolean isExampleRow(BuildingImportData data) {
        if (data == null) return false;
        return (data.getBuildingCode() != null && data.getBuildingCode().startsWith("EXAMPLE"))
                || (data.getDescription() != null && data.getDescription().contains("【示例】"));
    }

    private String getDormTypeText(Building building) {
        if (building == null || building.getBuildingType() == null || building.getBuildingType() == 1) {
            return "-";
        }
        if (building.getDormType() == null) {
            return "未设置";
        }
        if (building.getDormType() == 1) {
            return "男";
        }
        if (building.getDormType() == 2) {
            return "女";
        }
        if (building.getDormType() == 3) {
            return "混合楼";
        }
        return "未设置";
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择文件");
        }
        long maxSize = 300L * 1024 * 1024;
        if (file.getSize() > maxSize) {
            throw new BusinessException("文件大小不能超过300MB");
        }
        String filename = file.getOriginalFilename();
        if (filename == null || (!filename.endsWith(".xls") && !filename.endsWith(".xlsx"))) {
            throw new BusinessException("仅支持.xls或.xlsx格式文件");
        }
    }

    private List<String> validateImportRow(BuildingImportData data, int rowIndex) {
        List<String> errors = new ArrayList<>();
        if (!StringUtils.hasText(data.getBuildingCode())) {
            errors.add("第" + rowIndex + "行: 楼栋编号不能为空");
        }
        if (!StringUtils.hasText(data.getBuildingName())) {
            errors.add("第" + rowIndex + "行: 楼栋名称不能为空");
        }
        if (!StringUtils.hasText(data.getBuildingType())) {
            errors.add("第" + rowIndex + "行: 楼栋类型不能为空");
        } else if (!"教学楼".equals(data.getBuildingType()) && !"宿舍楼".equals(data.getBuildingType())) {
            errors.add("第" + rowIndex + "行: 楼栋类型仅支持 教学楼/宿舍楼");
        }
        if (!StringUtils.hasText(data.getCampusName())) {
            errors.add("第" + rowIndex + "行: 所属校区不能为空");
        } else {
            Campus campus = campusMapper.selectOne(
                    new LambdaQueryWrapper<Campus>().eq(Campus::getCampusName, data.getCampusName()));
            if (campus == null) {
                errors.add("第" + rowIndex + "行: 所属校区不存在");
            }
        }
        if (data.getFloorCount() == null || data.getFloorCount() < 1) {
            errors.add("第" + rowIndex + "行: 主体层高不能为空且最小为1");
        }
        if ("宿舍楼".equals(data.getBuildingType())) {
            if (!StringUtils.hasText(data.getDormType())) {
                errors.add("第" + rowIndex + "行: 楼栋类型为宿舍楼时宿舍类型为必填项");
            } else if (!isValidDormType(data.getDormType())) {
                errors.add("第" + rowIndex + "行: 宿舍类型仅支持 男/女/混合楼 或 男生宿舍/女生宿舍/混合宿舍");
            }
        }
        if (StringUtils.hasText(data.getManagerEmployeeNo())) {
            SysUser manager = sysUserMapper.selectOne(
                    new LambdaQueryWrapper<SysUser>().eq(SysUser::getEmployeeNo, data.getManagerEmployeeNo()));
            if (manager == null) {
                errors.add("第" + rowIndex + "行: 宿管员学工号不存在");
            }
        }
        return errors;
    }

    private boolean isValidDormType(String s) {
        if (!StringUtils.hasText(s)) return false;
        return "男".equals(s) || "男生宿舍".equals(s)
                || "女".equals(s) || "女生宿舍".equals(s)
                || "混合楼".equals(s) || "混合宿舍".equals(s);
    }

    private Building convertImportData(BuildingImportData data) {
        Campus campus = campusMapper.selectOne(
                new LambdaQueryWrapper<Campus>().eq(Campus::getCampusName, data.getCampusName()));

        Building building = new Building();
        building.setBuildingCode(data.getBuildingCode());
        building.setBuildingName(data.getBuildingName());
        building.setBuildingType("宿舍楼".equals(data.getBuildingType()) ? 2 : 1);
        building.setCampusId(campus.getId());
        building.setFloorCount(data.getFloorCount());
        String dt = data.getDormType();
        if ("男".equals(dt) || "男生宿舍".equals(dt)) {
            building.setDormType(1);
        } else if ("女".equals(dt) || "女生宿舍".equals(dt)) {
            building.setDormType(2);
        } else if ("混合楼".equals(dt) || "混合宿舍".equals(dt)) {
            building.setDormType(3);
        }
        if (StringUtils.hasText(data.getManagerEmployeeNo())) {
            SysUser manager = sysUserMapper.selectOne(
                    new LambdaQueryWrapper<SysUser>().eq(SysUser::getEmployeeNo, data.getManagerEmployeeNo()));
            building.setManagerId(manager.getId());
        }
        building.setDescription(data.getDescription());
        return building;
    }

    @Data
    public static class BuildingImportData {
        @ExcelProperty("所属校区")
        private String campusName;
        @ExcelProperty("楼栋类型")
        private String buildingType;
        @ExcelProperty("楼栋编号")
        private String buildingCode;
        @ExcelProperty("楼栋名称")
        private String buildingName;
        @ExcelProperty("主体层高")
        private Integer floorCount;
        @ExcelProperty("宿舍类型")
        private String dormType;
        @ExcelProperty("宿管员学工号")
        private String managerEmployeeNo;
        @ExcelProperty("描述")
        private String description;
    }

    @Data
    public static class BuildingExportData {
        @ExcelProperty("所属校区")
        private String campusName;
        @ExcelProperty("楼栋类型")
        private String buildingType;
        @ExcelProperty("楼栋编号")
        private String buildingCode;
        @ExcelProperty("楼栋名称")
        private String buildingName;
        @ExcelProperty("主体层高")
        private Integer floorCount;
        @ExcelProperty("宿舍类型")
        private String dormType;
        @ExcelProperty("宿管员学工号")
        private String managerEmployeeNo;
        @ExcelProperty("宿管员姓名")
        private String managerName;
        @ExcelProperty("描述")
        private String description;
    }
}
