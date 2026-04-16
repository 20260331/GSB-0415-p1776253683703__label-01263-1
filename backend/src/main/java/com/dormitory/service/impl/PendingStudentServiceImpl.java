package com.dormitory.service.impl;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.write.style.HorizontalCellStyleStrategy;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.metadata.style.WriteFont;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import com.alibaba.excel.read.listener.ReadListener;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dormitory.common.PageResult;
import com.dormitory.entity.PendingStudent;
import com.dormitory.entity.Student;
import com.dormitory.entity.Campus;
import com.dormitory.exception.BusinessException;
import com.dormitory.mapper.CampusMapper;
import com.dormitory.mapper.PendingStudentMapper;
import com.dormitory.mapper.StudentMapper;
import com.dormitory.service.PendingStudentService;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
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
public class PendingStudentServiceImpl implements PendingStudentService {

    @Resource
    private PendingStudentMapper pendingStudentMapper;

    @Resource
    private StudentMapper studentMapper;

    @Resource
    private CampusMapper campusMapper;

    @Override
    public PageResult<Student> page(Integer current, Integer size, Long campusId,
                                    Long departmentId, Long majorId, String grade,
                                    Long classId, Integer gender, String name, String studentNo) {
        Page<Student> pageParam = new Page<>(current, size);
        IPage<Student> page = studentMapper.selectPendingStudentPage(pageParam, campusId, departmentId, majorId,
                grade, classId, gender, name, studentNo);
        return new PageResult<>(page.getRecords(), page.getTotal(), page.getSize(), page.getCurrent());
    }

    @Override
    public Map<String, Long> getStats(Long campusId) {
        Map<String, Long> stats = new HashMap<>();

        List<PendingStudent> allPending = pendingStudentMapper.selectList(
                new LambdaQueryWrapper<PendingStudent>());
        long total = 0;
        long male = 0;
        long female = 0;

        for (PendingStudent ps : allPending) {
            Student student = studentMapper.selectById(ps.getStudentId());
            if (student == null) {
                continue;
            }
            if (campusId != null && !campusId.equals(student.getCampusId())) {
                continue;
            }
            total++;
            if (student.getGender() != null && student.getGender() == 1) {
                male++;
            } else if (student.getGender() != null && student.getGender() == 2) {
                female++;
            }
        }

        stats.put("total", total);
        stats.put("male", male);
        stats.put("female", female);
        return stats;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void importAll() {
        List<Student> unallocated = studentMapper.selectList(
                new LambdaQueryWrapper<Student>().isNull(Student::getBedId));

        int insertCount = 0;
        int restoreCount = 0;
        for (Student student : unallocated) {
            PendingStudent existing = pendingStudentMapper.selectByStudentIdIgnoreDeleted(student.getId());
            if (existing == null) {
                PendingStudent ps = new PendingStudent();
                ps.setStudentId(student.getId());
                pendingStudentMapper.insert(ps);
                insertCount++;
            } else if (existing.getDeleted() != null && existing.getDeleted() == 1) {
                restoreCount += pendingStudentMapper.restoreByStudentId(student.getId());
            }
        }
        log.info("全量导入待分配学生: 新增 {} 人, 恢复 {} 人", insertCount, restoreCount);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addByCondition(Long departmentId, Long majorId, String grade, Long classId) {
        LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<Student>()
                .isNull(Student::getBedId);
        if (departmentId != null) {
            wrapper.eq(Student::getDepartmentId, departmentId);
        }
        if (majorId != null) {
            wrapper.eq(Student::getMajorId, majorId);
        }
        if (StringUtils.hasText(grade)) {
            wrapper.eq(Student::getGrade, grade);
        }
        if (classId != null) {
            wrapper.eq(Student::getClassId, classId);
        }

        List<Student> students = studentMapper.selectList(wrapper);
        int insertCount = 0;
        int restoreCount = 0;
        for (Student student : students) {
            PendingStudent existing = pendingStudentMapper.selectByStudentIdIgnoreDeleted(student.getId());
            if (existing == null) {
                PendingStudent ps = new PendingStudent();
                ps.setStudentId(student.getId());
                pendingStudentMapper.insert(ps);
                insertCount++;
            } else if (existing.getDeleted() != null && existing.getDeleted() == 1) {
                restoreCount += pendingStudentMapper.restoreByStudentId(student.getId());
            }
        }
        log.info("按条件导入待分配学生: 新增 {} 人, 恢复 {} 人", insertCount, restoreCount);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addByIds(List<Long> studentIds) {
        if (studentIds == null || studentIds.isEmpty()) {
            return;
        }
        int insertCount = 0;
        int restoreCount = 0;
        for (Long studentId : studentIds) {
            Student student = studentMapper.selectById(studentId);
            if (student == null || student.getBedId() != null) {
                continue;
            }
            PendingStudent existing = pendingStudentMapper.selectByStudentIdIgnoreDeleted(studentId);
            if (existing == null) {
                PendingStudent ps = new PendingStudent();
                ps.setStudentId(studentId);
                pendingStudentMapper.insert(ps);
                insertCount++;
            } else if (existing.getDeleted() != null && existing.getDeleted() == 1) {
                restoreCount += pendingStudentMapper.restoreByStudentId(studentId);
            }
        }
        log.info("按ID导入待分配学生: 新增 {} 人, 恢复 {} 人", insertCount, restoreCount);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<String> importFromFile(MultipartFile file) {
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

        List<String> errors = new ArrayList<>();
        List<PendingImportRow> rowList = new ArrayList<>();

        try {
            EasyExcel.read(file.getInputStream(), PendingImportData.class, new ReadListener<PendingImportData>() {
                private int rowIndex = 1;

                @Override
                public void invoke(PendingImportData data, AnalysisContext context) {
                    rowIndex++;
                    if (data != null && data.getStudentNo() != null && data.getStudentNo().startsWith("EXAMPLE")) {
                        return;
                    }
                    if (!StringUtils.hasText(data.getCampusName())) {
                        errors.add("第" + rowIndex + "行: 所属校区不能为空");
                    }
                    if (!StringUtils.hasText(data.getStudentNo())) {
                        errors.add("第" + rowIndex + "行: 学号不能为空");
                    }
                    if (!StringUtils.hasText(data.getCampusName()) || !StringUtils.hasText(data.getStudentNo())) {
                        return;
                    }
                    rowList.add(new PendingImportRow(rowIndex, data));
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

        Set<Long> importStudentIds = new HashSet<>();
        Set<Long> restoreStudentIds = new HashSet<>();
        for (PendingImportRow row : rowList) {
            String studentNo = row.getData().getStudentNo();
            String campusName = row.getData().getCampusName();

            Campus campus = campusMapper.selectOne(
                    new LambdaQueryWrapper<Campus>().eq(Campus::getCampusName, campusName));
            if (campus == null) {
                errors.add("第" + row.getRowIndex() + "行: 所属校区不存在");
                continue;
            }

            Student student = studentMapper.selectOne(
                    new LambdaQueryWrapper<Student>().eq(Student::getStudentNo, studentNo));
            if (student == null) {
                errors.add("第" + row.getRowIndex() + "行: 学号 " + studentNo + " 不存在");
                continue;
            }
            if (!campus.getId().equals(student.getCampusId())) {
                errors.add("第" + row.getRowIndex() + "行: 学号 " + studentNo + " 不属于校区 " + campusName);
                continue;
            }
            if (student.getBedId() != null) {
                errors.add("第" + row.getRowIndex() + "行: 学号 " + studentNo + " 已分配床位");
                continue;
            }
            PendingStudent existing = pendingStudentMapper.selectByStudentIdIgnoreDeleted(student.getId());
            if (existing != null) {
                if (existing.getDeleted() != null && existing.getDeleted() == 0) {
                    errors.add("第" + row.getRowIndex() + "行: 学号 " + studentNo + " 已在待分配名单中");
                    continue;
                }
                restoreStudentIds.add(student.getId());
                continue;
            }
            if (!importStudentIds.add(student.getId())) {
                errors.add("第" + row.getRowIndex() + "行: 导入文件内学号重复");
            }
        }

        if (!errors.isEmpty()) {
            return errors;
        }

        int insertCount = 0;
        for (Long studentId : importStudentIds) {
            PendingStudent ps = new PendingStudent();
            ps.setStudentId(studentId);
            pendingStudentMapper.insert(ps);
            insertCount++;
        }
        int restoreCount = 0;
        for (Long studentId : restoreStudentIds) {
            restoreCount += pendingStudentMapper.restoreByStudentId(studentId);
        }
        log.info("从文件导入待分配学生: 新增 {} 人, 恢复 {} 人", insertCount, restoreCount);
        return errors;
    }

    @Override
    public void export(Long campusId, Long departmentId, Long majorId, String grade,
                       Long classId, Integer gender, String name, String studentNo,
                       HttpServletResponse response) {
        Page<Student> pageParam = new Page<>(1, Integer.MAX_VALUE);
        IPage<Student> page = studentMapper.selectPendingStudentPage(pageParam, campusId, departmentId, majorId,
                grade, classId, gender, name, studentNo);
        List<Student> students = page.getRecords();

        List<PendingExportData> exportData = new ArrayList<>();
        for (Student s : students) {
            PendingExportData data = new PendingExportData();
            data.setCampusName(s.getCampusName());
            data.setStudentNo(s.getStudentNo());
            data.setName(s.getName());
            data.setGender(s.getGender() != null && s.getGender() == 1 ? "男" : "女");
            data.setDepartmentName(s.getDepartmentName());
            data.setMajorName(s.getMajorName());
            data.setClassName(s.getClassName());
            data.setGrade(s.getGrade());
            data.setPhone(s.getPhone());
            exportData.add(data);
        }

        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = URLEncoder.encode("待分配学生", "UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");

            EasyExcel.write(response.getOutputStream(), PendingExportData.class)
                    .sheet("待分配学生")
                    .doWrite(exportData);
        } catch (IOException e) {
            throw new BusinessException("导出失败");
        }
    }

    @Override
    public void downloadTemplate(HttpServletResponse response) {
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = URLEncoder.encode("待分配学生导入模板", "UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");

            WriteCellStyle headStyle = new WriteCellStyle();
            WriteFont headFont = new WriteFont();
            headFont.setBold(true);
            headFont.setFontHeightInPoints((short) 12);
            headStyle.setWriteFont(headFont);
            headStyle.setHorizontalAlignment(HorizontalAlignment.CENTER);
            HorizontalCellStyleStrategy strategy = new HorizontalCellStyleStrategy(headStyle, new WriteCellStyle());

            List<Campus> campuses = campusMapper.selectList(
                    new LambdaQueryWrapper<Campus>().orderByAsc(Campus::getId));
            String campus1 = campuses.isEmpty() ? "东校区" : campuses.get(0).getCampusName();
            String campus2 = campuses.size() > 1 ? campuses.get(1).getCampusName() : campus1;

            List<PendingImportData> exampleRows = new ArrayList<>();
            PendingImportData ex1 = new PendingImportData();
            ex1.setCampusName(campus1);
            ex1.setStudentNo("EXAMPLE001");
            ex1.setName("示例学生1");
            ex1.setGender("男");
            ex1.setDepartmentName("计算机学院");
            ex1.setMajorName("软件工程");
            ex1.setClassName("软工2201");
            ex1.setGrade("2022");
            ex1.setPhone("13800138001");
            exampleRows.add(ex1);
            PendingImportData ex2 = new PendingImportData();
            ex2.setCampusName(campus2);
            ex2.setStudentNo("EXAMPLE002");
            ex2.setName("示例学生2");
            ex2.setGender("女");
            ex2.setDepartmentName("经济学院");
            ex2.setMajorName("金融学");
            ex2.setClassName("金融2201");
            ex2.setGrade("2022");
            ex2.setPhone("13800138002");
            exampleRows.add(ex2);

            ExcelWriter excelWriter = EasyExcel.write(response.getOutputStream(), PendingImportData.class)
                    .registerWriteHandler(strategy)
                    .build();

            WriteSheet dataSheet = EasyExcel.writerSheet(0, "待分配学生").build();
            excelWriter.write(exampleRows, dataSheet);

            List<List<String>> instructionHead = Collections.singletonList(Collections.singletonList("填写说明"));
            List<List<String>> instructionData = Arrays.asList(
                    Collections.singletonList("待分配学生导入模板填写说明"),
                    Collections.singletonList(""),
                    Collections.singletonList("表头：所属校区、学号、姓名、性别、院系、专业、班级、年级、联系电话"),
                    Collections.singletonList(""),
                    Collections.singletonList("必填：所属校区、学号（用于匹配学生，其他列可填作参考）"),
                    Collections.singletonList("所属校区：填系统内已有校区名称"),
                    Collections.singletonList("学号：填学生信息管理中已存在的学号，且该学生未分配床位"),
                    Collections.singletonList(""),
                    Collections.singletonList("请在上方「待分配学生」sheet 填写数据，导入前请删除示例行")
            );
            WriteSheet instructionSheet = EasyExcel.writerSheet(1, "填写说明").head(instructionHead).build();
            excelWriter.write(instructionData, instructionSheet);

            excelWriter.finish();
        } catch (IOException e) {
            throw new BusinessException("模板下载失败");
        }
    }

    @Override
    public void delete(Long id) {
        pendingStudentMapper.deleteById(id);
        log.info("移除待分配学生: id={}", id);
    }

    @Override
    public void batchDelete(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException("请选择要移除的记录");
        }
        pendingStudentMapper.deleteBatchIds(ids);
        log.info("批量移除待分配学生: ids={}", ids);
    }

    @Data
    public static class PendingImportData {
        @ExcelProperty("所属校区")
        private String campusName;
        @ExcelProperty("学号")
        private String studentNo;
        @ExcelProperty("姓名")
        private String name;
        @ExcelProperty("性别")
        private String gender;
        @ExcelProperty("院系")
        private String departmentName;
        @ExcelProperty("专业")
        private String majorName;
        @ExcelProperty("班级")
        private String className;
        @ExcelProperty("年级")
        private String grade;
        @ExcelProperty("联系电话")
        private String phone;
    }

    @Data
    private static class PendingImportRow {
        private int rowIndex;
        private PendingImportData data;

        public PendingImportRow(int rowIndex, PendingImportData data) {
            this.rowIndex = rowIndex;
            this.data = data;
        }
    }

    @Data
    public static class PendingExportData {
        @ExcelProperty("所属校区")
        private String campusName;
        @ExcelProperty("学号")
        private String studentNo;
        @ExcelProperty("姓名")
        private String name;
        @ExcelProperty("性别")
        private String gender;
        @ExcelProperty("院系")
        private String departmentName;
        @ExcelProperty("专业")
        private String majorName;
        @ExcelProperty("班级")
        private String className;
        @ExcelProperty("年级")
        private String grade;
        @ExcelProperty("联系电话")
        private String phone;
    }
}
