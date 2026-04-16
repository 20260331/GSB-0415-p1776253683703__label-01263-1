package com.dormitory.service.impl;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.read.listener.ReadListener;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.metadata.style.WriteFont;
import com.alibaba.excel.write.style.HorizontalCellStyleStrategy;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dormitory.common.PageResult;
import com.dormitory.dto.RoomBatchDTO;
import com.dormitory.dto.RoomDTO;
import com.dormitory.dto.RoomQueryDTO;
import com.dormitory.entity.*;
import com.dormitory.exception.BusinessException;
import com.dormitory.mapper.*;
import com.dormitory.service.RoomService;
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
public class RoomServiceImpl implements RoomService {

    @Resource
    private RoomMapper roomMapper;

    @Resource
    private BuildingMapper buildingMapper;

    @Resource
    private CampusMapper campusMapper;

    @Resource
    private BedMapper bedMapper;

    @Resource
    private StudentMapper studentMapper;

    @Override
    public PageResult<Room> page(RoomQueryDTO query) {
        Page<Room> pageParam = new Page<>(query.getCurrent(), query.getSize());
        IPage<Room> page = roomMapper.selectRoomPage(pageParam, query);
        return new PageResult<>(page.getRecords(), page.getTotal(), page.getSize(), page.getCurrent());
    }

    @Override
    public Room getById(Long id) {
        Room room = roomMapper.selectRoomDetail(id);
        if (room == null) {
            throw new BusinessException("寝室不存在");
        }
        return room;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void add(RoomDTO dto) {
        Long count = roomMapper.selectCount(
                new LambdaQueryWrapper<Room>().eq(Room::getRoomCode, dto.getRoomCode()));
        if (count > 0) {
            throw new BusinessException("寝室编号全平台唯一，不可重复");
        }
        count = roomMapper.selectCount(
                new LambdaQueryWrapper<Room>().eq(Room::getRoomName, dto.getRoomName()));
        if (count > 0) {
            throw new BusinessException("寝室名称全平台唯一，不可重复");
        }

        Room room = new Room();
        room.setRoomCode(dto.getRoomCode());
        room.setRoomName(dto.getRoomName());
        room.setBuildingId(dto.getBuildingId());
        room.setFloorNumber(dto.getFloorNumber());
        room.setRoomType(dto.getRoomType());
        room.setBedCount(dto.getBedCount());
        room.setDescription(dto.getDescription());
        roomMapper.insert(room);

        createBeds(room.getId(), dto.getBedCount());
        // 组织区域树由 OrganizationService.getAreaTree() 从 room 表动态加载，无需单独插入
        log.info("新增寝室: {}", room.getRoomName());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchAdd(RoomBatchDTO dto) {
        Building building = buildingMapper.selectById(dto.getBuildingId());
        if (building == null) {
            throw new BusinessException("楼栋不存在");
        }
        if (dto.getRoomType() != null && dto.getRoomType() == 3) {
            throw new BusinessException("批量添加仅支持男寝或女寝，不支持混合寝");
        }

        String codePrefix = building.getBuildingCode() != null ? building.getBuildingCode() + "-" : "B" + dto.getBuildingId() + "-";
        for (int floor = dto.getStartFloor(); floor <= dto.getEndFloor(); floor++) {
            for (int seq = 1; seq <= dto.getRoomsPerFloor(); seq++) {
                String roomCode = codePrefix + String.format("%d%02d", floor, seq);
                String roomName = building.getBuildingName() + "-" + String.format("%d%02d", floor, seq);

                Room existing = roomMapper.selectOne(
                        new LambdaQueryWrapper<Room>()
                                .eq(Room::getBuildingId, dto.getBuildingId())
                                .eq(Room::getRoomName, roomName));
                if (existing != null) {
                    existing.setRoomName(roomName);
                    existing.setRoomType(dto.getRoomType());
                    existing.setBedCount(dto.getBedCount());
                    existing.setDescription(dto.getDescription());
                    roomMapper.updateById(existing);

                    bedMapper.delete(
                            new LambdaQueryWrapper<Bed>().eq(Bed::getRoomId, existing.getId()));
                    createBeds(existing.getId(), dto.getBedCount());
                } else {
                    Room room = new Room();
                    room.setRoomCode(roomCode);
                    room.setRoomName(roomName);
                    room.setBuildingId(dto.getBuildingId());
                    room.setFloorNumber(floor);
                    room.setRoomType(dto.getRoomType());
                    room.setBedCount(dto.getBedCount());
                    room.setDescription(dto.getDescription());
                    roomMapper.insert(room);
                    createBeds(room.getId(), dto.getBedCount());
                }
            }
        }
        log.info("批量新增寝室: buildingId={}, floors={}-{}, roomsPerFloor={}",
                dto.getBuildingId(), dto.getStartFloor(), dto.getEndFloor(), dto.getRoomsPerFloor());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(RoomDTO dto) {
        if (dto.getId() == null) {
            throw new BusinessException("寝室ID不能为空");
        }
        Room existing = roomMapper.selectById(dto.getId());
        if (existing == null) {
            throw new BusinessException("寝室不存在");
        }

        Long count = roomMapper.selectCount(
                new LambdaQueryWrapper<Room>()
                        .eq(Room::getRoomCode, dto.getRoomCode())
                        .ne(Room::getId, dto.getId()));
        if (count > 0) {
            throw new BusinessException("寝室编号全平台唯一，不可重复");
        }
        count = roomMapper.selectCount(
                new LambdaQueryWrapper<Room>()
                        .eq(Room::getRoomName, dto.getRoomName())
                        .ne(Room::getId, dto.getId()));
        if (count > 0) {
            throw new BusinessException("寝室名称全平台唯一，不可重复");
        }

        existing.setRoomCode(dto.getRoomCode());
        existing.setRoomName(dto.getRoomName());
        existing.setRoomType(dto.getRoomType());
        existing.setBedCount(dto.getBedCount());
        existing.setDescription(dto.getDescription());
        roomMapper.updateById(existing);
        log.info("更新寝室: id={}, name={}", dto.getId(), dto.getRoomName());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Room room = roomMapper.selectById(id);
        if (room == null) {
            throw new BusinessException("寝室不存在");
        }
        unbindStudentsInRoom(id);
        roomMapper.deleteById(id);
        log.info("删除寝室: id={}", id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchDelete(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException("请选择要删除的寝室");
        }
        for (Long id : ids) {
            unbindStudentsInRoom(id);
        }
        roomMapper.deleteBatchIds(ids);
        log.info("批量删除寝室: ids={}", ids);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<String> importRooms(MultipartFile file) {
        validateFile(file);
        List<String> errors = new ArrayList<>();
        List<RoomImportRow> rowList = new ArrayList<>();

        try {
            EasyExcel.read(file.getInputStream(), RoomImportData.class, new ReadListener<RoomImportData>() {
                private int rowIndex = 1;

                @Override
                public void invoke(RoomImportData data, AnalysisContext context) {
                    rowIndex++;
                    if (isExampleRow(data)) return;
                    List<String> rowErrors = validateImportRow(data, rowIndex);
                    if (!rowErrors.isEmpty()) {
                        errors.addAll(rowErrors);
                    } else {
                        rowList.add(new RoomImportRow(rowIndex, data));
                    }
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

        Set<String> duplicateKeys = new HashSet<>();
        for (RoomImportRow row : rowList) {
            RoomImportData data = row.getData();
            Campus campus = campusMapper.selectOne(
                    new LambdaQueryWrapper<Campus>().eq(Campus::getCampusName, data.getCampusName()));
            if (campus == null) {
                errors.add("第" + row.getRowIndex() + "行: 所属校区不存在");
                continue;
            }

            Building building = buildingMapper.selectOne(
                    new LambdaQueryWrapper<Building>()
                            .eq(Building::getCampusId, campus.getId())
                            .eq(Building::getBuildingName, data.getBuildingName())
                            .eq(Building::getBuildingType, 2));
            if (building == null) {
                errors.add("第" + row.getRowIndex() + "行: 所属楼栋不存在或非宿舍楼");
                continue;
            }

            if (data.getFloorNumber() > building.getFloorCount()) {
                errors.add("第" + row.getRowIndex() + "行: 所属楼层不能超过楼栋主体层高(" + building.getFloorCount() + ")");
            }

            String key = campus.getId() + "_" + building.getId() + "_" + data.getRoomCode();
            if (!duplicateKeys.add(key)) {
                errors.add("第" + row.getRowIndex() + "行: 导入文件内寝室编号重复");
            }

            Long count = roomMapper.selectCount(
                    new LambdaQueryWrapper<Room>().eq(Room::getRoomCode, data.getRoomCode()));
            if (count > 0) {
                errors.add("第" + row.getRowIndex() + "行: 寝室编号全平台唯一，已存在");
            }
            count = roomMapper.selectCount(
                    new LambdaQueryWrapper<Room>().eq(Room::getRoomName, data.getRoomName()));
            if (count > 0) {
                errors.add("第" + row.getRowIndex() + "行: 寝室名称全平台唯一，已存在");
            }
        }

        if (!errors.isEmpty()) {
            return errors;
        }

        for (RoomImportRow row : rowList) {
            RoomImportData data = row.getData();
            Campus campus = campusMapper.selectOne(
                    new LambdaQueryWrapper<Campus>().eq(Campus::getCampusName, data.getCampusName()));
            Building building = buildingMapper.selectOne(
                    new LambdaQueryWrapper<Building>()
                            .eq(Building::getCampusId, campus.getId())
                            .eq(Building::getBuildingType, 2)
                            .eq(Building::getBuildingName, data.getBuildingName()));
            Room room = new Room();
            room.setRoomCode(data.getRoomCode());
            room.setRoomName(data.getRoomName());
            room.setBuildingId(building.getId());
            room.setFloorNumber(data.getFloorNumber());
            room.setRoomType(parseRoomType(data.getRoomType()));
            room.setBedCount(data.getBedCount());
            room.setDescription(data.getDescription());
            roomMapper.insert(room);
            createBeds(room.getId(), data.getBedCount());
        }

        log.info("导入寝室 {} 条", rowList.size());
        return errors;
    }

    @Override
    public void exportRooms(RoomQueryDTO query, List<Long> ids, HttpServletResponse response) {
        List<Room> list = roomMapper.selectRoomForExport(query, ids);
        List<RoomExportData> exportData = new ArrayList<>();
        for (Room r : list) {
            RoomExportData data = new RoomExportData();
            data.setRoomCode(r.getRoomCode());
            data.setRoomName(r.getRoomName());
            data.setBuildingName(r.getBuildingName());
            data.setCampusName(r.getCampusName());
            data.setFloorNumber(r.getFloorNumber());
            data.setRoomType(r.getRoomType() == 1 ? "男寝" : r.getRoomType() == 2 ? "女寝" : "混合寝");
            data.setBedCount(r.getBedCount());
            data.setDescription(r.getDescription());
            exportData.add(data);
        }

        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = URLEncoder.encode("寝室信息", "UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");

            EasyExcel.write(response.getOutputStream(), RoomExportData.class)
                    .sheet("寝室信息")
                    .doWrite(exportData);
        } catch (IOException e) {
            throw new BusinessException("导出失败");
        }
    }

    @Override
    public void downloadTemplate(HttpServletResponse response) {
        List<Campus> campuses = campusMapper.selectList(
                new LambdaQueryWrapper<Campus>().orderByAsc(Campus::getId));
        List<Building> buildings = buildingMapper.selectList(
                new LambdaQueryWrapper<Building>().eq(Building::getBuildingType, 2).orderByAsc(Building::getBuildingCode));

        List<String> campusNames = new ArrayList<>();
        for (Campus c : campuses) {
            campusNames.add(c.getCampusName());
        }
        if (campusNames.isEmpty()) {
            campusNames.add("（请先在系统中添加校区）");
        }

        List<String> buildingNames = new ArrayList<>();
        for (Building b : buildings) {
            buildingNames.add(b.getBuildingName());
        }
        if (buildingNames.isEmpty()) {
            buildingNames.add("（请先在系统中添加宿舍楼）");
        }

        String[] floorOptions = new String[30];
        for (int i = 0; i < 30; i++) {
            floorOptions[i] = String.valueOf(i + 1);
        }

        String campusName = campusNames.get(0);
        String buildingName = buildingNames.isEmpty() ? "示例楼栋" : buildingNames.get(0);

        List<RoomImportData> exampleRows = new ArrayList<>();
        RoomImportData ex1 = new RoomImportData();
        ex1.setCampusName(campusName);
        ex1.setRoomCode("EXAMPLE101");
        ex1.setRoomName("示例-101寝室");
        ex1.setBuildingName(buildingName);
        ex1.setFloorNumber(1);
        ex1.setRoomType("男寝");
        ex1.setBedCount(6);
        ex1.setDescription("【示例】寝室类型填男寝/女寝，导入前请删除本行");
        exampleRows.add(ex1);

        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = URLEncoder.encode("寝室导入模板", "UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");

            WriteCellStyle headStyle = new WriteCellStyle();
            WriteFont headFont = new WriteFont();
            headFont.setBold(true);
            headFont.setFontHeightInPoints((short) 12);
            headStyle.setWriteFont(headFont);
            headStyle.setHorizontalAlignment(HorizontalAlignment.CENTER);
            HorizontalCellStyleStrategy strategy = new HorizontalCellStyleStrategy(headStyle, new WriteCellStyle());

            EasyExcel.write(response.getOutputStream(), RoomImportData.class)
                    .registerWriteHandler(strategy)
                    .registerWriteHandler(new ExcelDropdownHandler(0, campusNames, 500))
                    .registerWriteHandler(new ExcelDropdownHandler(3, buildingNames, 500))
                    .registerWriteHandler(new ExcelDropdownHandler(4, floorOptions, 500))
                    .registerWriteHandler(new ExcelDropdownHandler(5, new String[]{"男寝", "女寝", "混合寝"}, 500))
                    .sheet("寝室信息")
                    .doWrite(exampleRows);
        } catch (IOException e) {
            throw new BusinessException("模板下载失败");
        }
    }

    private void createBeds(Long roomId, Integer bedCount) {
        for (int i = 1; i <= bedCount; i++) {
            Bed bed = new Bed();
            bed.setRoomId(roomId);
            bed.setBedNumber(i);
            bed.setBedCode(String.valueOf(i));
            bed.setStatus(0);
            bedMapper.insert(bed);
        }
    }

    private void unbindStudentsInRoom(Long roomId) {
        List<Bed> beds = bedMapper.selectList(
                new LambdaQueryWrapper<Bed>().eq(Bed::getRoomId, roomId));
        for (Bed bed : beds) {
            studentMapper.update(null,
                    new LambdaUpdateWrapper<Student>()
                            .eq(Student::getBedId, bed.getId())
                            .set(Student::getBedId, null));
        }
    }

    private boolean isExampleRow(RoomImportData data) {
        if (data == null) return false;
        return (data.getRoomCode() != null && data.getRoomCode().startsWith("EXAMPLE"))
                || (data.getDescription() != null && data.getDescription().contains("【示例】"));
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

    private List<String> validateImportRow(RoomImportData data, int rowIndex) {
        List<String> errors = new ArrayList<>();
        if (!StringUtils.hasText(data.getCampusName())) {
            errors.add("第" + rowIndex + "行: 所属校区不能为空");
        }
        if (!StringUtils.hasText(data.getRoomCode())) {
            errors.add("第" + rowIndex + "行: 寝室编号不能为空");
        }
        if (!StringUtils.hasText(data.getRoomName())) {
            errors.add("第" + rowIndex + "行: 寝室名称不能为空");
        }
        if (!StringUtils.hasText(data.getBuildingName())) {
            errors.add("第" + rowIndex + "行: 所属楼栋不能为空");
        }
        if (data.getFloorNumber() == null || data.getFloorNumber() < 1) {
            errors.add("第" + rowIndex + "行: 楼层不能为空且最小为1");
        }
        if (data.getBedCount() == null || data.getBedCount() < 1) {
            errors.add("第" + rowIndex + "行: 床位数不能为空且最小为1");
        }
        if (!StringUtils.hasText(data.getRoomType())) {
            errors.add("第" + rowIndex + "行: 寝室类型不能为空");
        } else if (!"男寝".equals(data.getRoomType())
                && !"女寝".equals(data.getRoomType())
                && !"混合寝".equals(data.getRoomType())
                && !"男生寝室".equals(data.getRoomType())
                && !"女生寝室".equals(data.getRoomType())
                && !"混合寝室".equals(data.getRoomType())) {
            errors.add("第" + rowIndex + "行: 寝室类型仅支持 男寝/女寝/混合寝");
        }
        return errors;
    }

    private Integer parseRoomType(String roomType) {
        if ("女寝".equals(roomType) || "女生寝室".equals(roomType)) {
            return 2;
        }
        if ("混合寝".equals(roomType) || "混合寝室".equals(roomType)) {
            return 3;
        }
        return 1;
    }

    @Data
    public static class RoomImportData {
        @ExcelProperty("所属校区")
        private String campusName;
        @ExcelProperty("寝室编号")
        private String roomCode;
        @ExcelProperty("寝室名称")
        private String roomName;
        @ExcelProperty("所属楼栋")
        private String buildingName;
        @ExcelProperty("楼层")
        private Integer floorNumber;
        @ExcelProperty("寝室类型")
        private String roomType;
        @ExcelProperty("床位数")
        private Integer bedCount;
        @ExcelProperty("描述")
        private String description;
    }

    @Data
    private static class RoomImportRow {
        private int rowIndex;
        private RoomImportData data;

        public RoomImportRow(int rowIndex, RoomImportData data) {
            this.rowIndex = rowIndex;
            this.data = data;
        }
    }

    @Data
    public static class RoomExportData {
        @ExcelProperty("所属校区")
        private String campusName;
        @ExcelProperty("所属楼栋")
        private String buildingName;
        @ExcelProperty("寝室编号")
        private String roomCode;
        @ExcelProperty("寝室名称")
        private String roomName;
        @ExcelProperty("所属楼层")
        private Integer floorNumber;
        @ExcelProperty("寝室类型")
        private String roomType;
        @ExcelProperty("床位数量")
        private Integer bedCount;
        @ExcelProperty("描述")
        private String description;
    }
}
