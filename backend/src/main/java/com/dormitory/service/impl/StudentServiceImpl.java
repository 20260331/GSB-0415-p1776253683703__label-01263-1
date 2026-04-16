package com.dormitory.service.impl;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.read.listener.ReadListener;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.metadata.style.WriteFont;
import com.alibaba.excel.write.style.HorizontalCellStyleStrategy;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dormitory.common.PageResult;
import com.dormitory.dto.ImportResultDTO;
import com.dormitory.dto.StudentDTO;
import com.dormitory.entity.*;
import com.dormitory.exception.BusinessException;
import com.dormitory.mapper.*;
import com.dormitory.service.StudentService;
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
public class StudentServiceImpl implements StudentService {

    @Resource
    private StudentMapper studentMapper;

    @Resource
    private CampusMapper campusMapper;

    @Resource
    private DepartmentMapper departmentMapper;

    @Resource
    private MajorMapper majorMapper;

    @Resource
    private ClassInfoMapper classInfoMapper;

    @Override
    public PageResult<Student> page(Integer current, Integer size, Long campusId,
                                    Long departmentId, Long majorId, String grade,
                                    Long classId, Integer gender, String name, String studentNo) {
        Page<Student> pageParam = new Page<>(current, size);
        IPage<Student> page = studentMapper.selectStudentPage(pageParam, campusId, departmentId, majorId,
                grade, classId, gender, name, studentNo);
        return new PageResult<>(page.getRecords(), page.getTotal(), page.getSize(), page.getCurrent());
    }

    @Override
    public Student getById(Long id) {
        Student student = studentMapper.selectStudentDetail(id);
        if (student == null) {
            throw new BusinessException("学生不存在");
        }
        return student;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void add(StudentDTO dto) {
        Long count = studentMapper.selectCount(
                new LambdaQueryWrapper<Student>().eq(Student::getStudentNo, dto.getStudentNo()));
        if (count > 0) {
            throw new BusinessException("学号已存在");
        }
        Student student = new Student();
        student.setStudentNo(dto.getStudentNo());
        student.setName(dto.getName());
        student.setGender(dto.getGender());
        student.setCampusId(dto.getCampusId());
        student.setDepartmentId(dto.getDepartmentId());
        student.setMajorId(dto.getMajorId());
        student.setClassId(dto.getClassId());
        student.setGrade(dto.getGrade());
        student.setPhone(dto.getPhone());
        student.setEducation(dto.getEducation());
        student.setStudentType(dto.getStudentType());
        studentMapper.insert(student);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(StudentDTO dto) {
        if (dto.getId() == null) {
            throw new BusinessException("学生ID不能为空");
        }
        Student existing = studentMapper.selectById(dto.getId());
        if (existing == null) {
            throw new BusinessException("学生不存在");
        }
        Long count = studentMapper.selectCount(
                new LambdaQueryWrapper<Student>()
                        .eq(Student::getStudentNo, dto.getStudentNo())
                        .ne(Student::getId, dto.getId()));
        if (count > 0) {
            throw new BusinessException("学号已存在");
        }
        existing.setStudentNo(dto.getStudentNo());
        existing.setName(dto.getName());
        existing.setGender(dto.getGender());
        existing.setCampusId(dto.getCampusId());
        existing.setDepartmentId(dto.getDepartmentId());
        existing.setMajorId(dto.getMajorId());
        existing.setClassId(dto.getClassId());
        existing.setGrade(dto.getGrade());
        existing.setPhone(dto.getPhone());
        existing.setEducation(dto.getEducation());
        existing.setStudentType(dto.getStudentType());
        studentMapper.updateById(existing);
    }

    @Override
    public List<Student> getUnallocated(Long campusId, Long departmentId, Long majorId,
                                        String grade, Long classId) {
        return studentMapper.selectUnallocatedStudents(campusId, departmentId, majorId, grade, classId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ImportResultDTO importStudents(MultipartFile file) {
        validateFile(file);
        ImportResultDTO result = new ImportResultDTO();
        List<StudentImportData> validDataList = new ArrayList<>();
        List<Integer> validRowIndexList = new ArrayList<>();

        try {
            EasyExcel.read(file.getInputStream(), StudentImportData.class, new ReadListener<StudentImportData>() {
                private int rowIndex = 1;

                @Override
                public void invoke(StudentImportData data, AnalysisContext context) {
                    rowIndex++;
                    result.setTotalRows(result.getTotalRows() + 1);
                    
                    List<String> rowErrors = validateImportRow(data, rowIndex);
                    if (!rowErrors.isEmpty()) {
                        result.addFailReasons(rowErrors);
                        return;
                    }
                    validDataList.add(data);
                    validRowIndexList.add(rowIndex);
                }

                @Override
                public void doAfterAllAnalysed(AnalysisContext context) {
                }
            }).sheet().doRead();
        } catch (IOException e) {
            throw new BusinessException("文件读取失败");
        }

        if (result.getTotalRows() == 0) {
            result.addFailReason("文件中没有数据，请检查文件内容");
            result.incrementFailCount();
            return result;
        }

        Set<String> seenStudentNos = new HashSet<>();
        List<Student> toInsert = new ArrayList<>();

        for (int i = 0; i < validDataList.size(); i++) {
            StudentImportData data = validDataList.get(i);
            int rowIndex = validRowIndexList.get(i);
            String studentNo = data.getStudentNo();

            Long count = studentMapper.selectCount(
                    new LambdaQueryWrapper<Student>()
                            .eq(Student::getStudentNo, studentNo));
            if (count > 0) {
                result.addSkipReason("第" + rowIndex + "行: 学号 " + studentNo + " 已存在，跳过");
                continue;
            }
            if (!seenStudentNos.add(studentNo)) {
                result.addSkipReason("第" + rowIndex + "行: 学号 " + studentNo + " 在本批导入中重复，跳过");
                continue;
            }

            Student student = convertImportData(data);
            toInsert.add(student);
        }

        for (Student student : toInsert) {
            studentMapper.insert(student);
        }
        result.setSuccessCount(toInsert.size());

        log.info("导入学生完成: 总计{}条, 成功{}条, 跳过{}条, 失败{}条",
                result.getTotalRows(), result.getSuccessCount(), 
                result.getSkipCount(), result.getFailCount());
        return result;
    }

    @Override
    public void exportStudents(Long campusId, Long departmentId, Long majorId, String grade,
                               Long classId, Integer gender, String name, String studentNo,
                               List<Long> ids, HttpServletResponse response) {
        List<Student> list = studentMapper.selectStudentForExport(campusId, departmentId, majorId,
                grade, classId, gender, name, studentNo, ids);
        List<StudentExportData> exportData = new ArrayList<>();
        for (Student s : list) {
            StudentExportData data = new StudentExportData();
            data.setStudentNo(s.getStudentNo());
            data.setName(s.getName());
            data.setGender(s.getGender() == 1 ? "男" : "女");
            data.setCampusName(s.getCampusName());
            data.setDepartmentName(s.getDepartmentName());
            data.setMajorName(s.getMajorName());
            data.setClassName(s.getClassName());
            data.setGrade(s.getGrade());
            data.setPhone(s.getPhone());
            data.setEducation(s.getEducation());
            data.setStudentType(s.getStudentType());
            data.setBedInfo(s.getBedInfo());
            exportData.add(data);
        }

        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = URLEncoder.encode("学生信息", "UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");

            EasyExcel.write(response.getOutputStream(), StudentExportData.class)
                    .sheet("学生信息")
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

        List<StudentImportData> exampleRows = new ArrayList<>();
        StudentImportData ex1 = new StudentImportData();
        ex1.setStudentNo("2024001001");
        ex1.setName("张三");
        ex1.setGender("男");
        ex1.setCampusName(campusName);
        ex1.setDepartmentName("计算机学院");
        ex1.setMajorName("软件工程");
        ex1.setClassName("软件2401班");
        ex1.setGrade("2024");
        ex1.setPhone("13800138001");
        ex1.setEducation("本科");
        ex1.setStudentType("普通");
        exampleRows.add(ex1);

        StudentImportData ex2 = new StudentImportData();
        ex2.setStudentNo("2024001002");
        ex2.setName("李四");
        ex2.setGender("女");
        ex2.setCampusName(campusName);
        ex2.setDepartmentName("计算机学院");
        ex2.setMajorName("软件工程");
        ex2.setClassName("软件2401班");
        ex2.setGrade("2024");
        ex2.setPhone("13800138002");
        ex2.setEducation("本科");
        ex2.setStudentType("普通");
        exampleRows.add(ex2);

        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = URLEncoder.encode("学生导入模板", "UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");

            WriteCellStyle headStyle = new WriteCellStyle();
            WriteFont headFont = new WriteFont();
            headFont.setBold(true);
            headFont.setFontHeightInPoints((short) 12);
            headStyle.setWriteFont(headFont);
            headStyle.setHorizontalAlignment(HorizontalAlignment.CENTER);
            HorizontalCellStyleStrategy strategy = new HorizontalCellStyleStrategy(headStyle, new WriteCellStyle());

            ExcelWriter excelWriter = EasyExcel.write(response.getOutputStream(), StudentImportData.class)
                    .registerWriteHandler(strategy)
                    .registerWriteHandler(new ExcelDropdownHandler(2, new String[]{"男", "女"}, 500))
                    .registerWriteHandler(new ExcelDropdownHandler(3, campusNames, 500))
                    .build();

            WriteSheet dataSheet = EasyExcel.writerSheet(0, "学生信息").build();
            excelWriter.write(exampleRows, dataSheet);

            List<List<String>> instructionHead = Collections.singletonList(Collections.singletonList("填写说明"));
            List<List<String>> instructionData = Arrays.asList(
                    Collections.singletonList("学生导入模板填写说明"),
                    Collections.singletonList(""),
                    Collections.singletonList("【重要】学号为必填字段，且不能与系统中已有学号重复！"),
                    Collections.singletonList(""),
                    Collections.singletonList("表头顺序（从左到右）：学号、姓名、性别、所属校区、院系、专业、班级、年级、手机号、学历、学生类型"),
                    Collections.singletonList(""),
                    Collections.singletonList("性别：男 或 女"),
                    Collections.singletonList("院系/专业/班级需与系统中已有数据匹配，可选填"),
                    Collections.singletonList(""),
                    Collections.singletonList("请直接修改示例数据或添加新行，确保学号唯一")
            );
            WriteSheet instructionSheet = EasyExcel.writerSheet(1, "填写说明").head(instructionHead).build();
            excelWriter.write(instructionData, instructionSheet);

            excelWriter.finish();
        } catch (IOException e) {
            throw new BusinessException("模板下载失败");
        }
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

    private List<String> validateImportRow(StudentImportData data, int rowIndex) {
        List<String> errors = new ArrayList<>();
        if (!StringUtils.hasText(data.getStudentNo())) {
            errors.add("第" + rowIndex + "行: 学号不能为空");
        } else if (!data.getStudentNo().matches("^\\d+$")) {
            errors.add("第" + rowIndex + "行: 学号只能填写数字");
        }
        if (!StringUtils.hasText(data.getName())) {
            errors.add("第" + rowIndex + "行: 姓名不能为空");
        }
        if (!StringUtils.hasText(data.getGender())) {
            errors.add("第" + rowIndex + "行: 性别不能为空");
        } else if (!"男".equals(data.getGender()) && !"女".equals(data.getGender())) {
            errors.add("第" + rowIndex + "行: 性别仅支持 男/女");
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
        if (StringUtils.hasText(data.getDepartmentName())) {
            Department dept = departmentMapper.selectOne(
                    new LambdaQueryWrapper<Department>().eq(Department::getDeptName, data.getDepartmentName()));
            if (dept == null) {
                errors.add("第" + rowIndex + "行: 院系不存在");
            }
        }
        if (StringUtils.hasText(data.getMajorName())) {
            Major major = majorMapper.selectOne(
                    new LambdaQueryWrapper<Major>().eq(Major::getMajorName, data.getMajorName()));
            if (major == null) {
                errors.add("第" + rowIndex + "行: 专业不存在");
            }
        }
        if (StringUtils.hasText(data.getClassName())) {
            ClassInfo classInfo = classInfoMapper.selectOne(
                    new LambdaQueryWrapper<ClassInfo>().eq(ClassInfo::getClassName, data.getClassName()));
            if (classInfo == null) {
                errors.add("第" + rowIndex + "行: 班级不存在");
            }
        }
        if (StringUtils.hasText(data.getPhone()) && !data.getPhone().matches("^1[3-9]\\d{9}$")) {
            errors.add("第" + rowIndex + "行: 手机号格式不正确");
        }
        return errors;
    }

    private Student convertImportData(StudentImportData data) {
        Campus campus = campusMapper.selectOne(
                new LambdaQueryWrapper<Campus>().eq(Campus::getCampusName, data.getCampusName()));

        Student student = new Student();
        student.setStudentNo(data.getStudentNo());
        student.setName(data.getName());
        student.setGender("男".equals(data.getGender()) ? 1 : 2);
        student.setCampusId(campus.getId());
        student.setGrade(data.getGrade());
        student.setPhone(data.getPhone());
        student.setEducation(data.getEducation());
        student.setStudentType(data.getStudentType());

        if (StringUtils.hasText(data.getDepartmentName())) {
            Department dept = departmentMapper.selectOne(
                    new LambdaQueryWrapper<Department>().eq(Department::getDeptName, data.getDepartmentName()));
            if (dept != null) {
                student.setDepartmentId(dept.getId());
            }
        }
        if (StringUtils.hasText(data.getMajorName())) {
            Major major = majorMapper.selectOne(
                    new LambdaQueryWrapper<Major>().eq(Major::getMajorName, data.getMajorName()));
            if (major != null) {
                student.setMajorId(major.getId());
            }
        }
        if (StringUtils.hasText(data.getClassName())) {
            ClassInfo classInfo = classInfoMapper.selectOne(
                    new LambdaQueryWrapper<ClassInfo>().eq(ClassInfo::getClassName, data.getClassName()));
            if (classInfo != null) {
                student.setClassId(classInfo.getId());
            }
        }
        return student;
    }

    @Data
    public static class StudentImportData {
        @ExcelProperty("学号")
        private String studentNo;
        @ExcelProperty("姓名")
        private String name;
        @ExcelProperty("性别")
        private String gender;
        @ExcelProperty("所属校区")
        private String campusName;
        @ExcelProperty("院系")
        private String departmentName;
        @ExcelProperty("专业")
        private String majorName;
        @ExcelProperty("班级")
        private String className;
        @ExcelProperty("年级")
        private String grade;
        @ExcelProperty("手机号")
        private String phone;
        @ExcelProperty("学历")
        private String education;
        @ExcelProperty("学生类型")
        private String studentType;
    }

    @Data
    public static class StudentExportData {
        @ExcelProperty("学号")
        private String studentNo;
        @ExcelProperty("姓名")
        private String name;
        @ExcelProperty("性别")
        private String gender;
        @ExcelProperty("所属校区")
        private String campusName;
        @ExcelProperty("院系")
        private String departmentName;
        @ExcelProperty("专业")
        private String majorName;
        @ExcelProperty("班级")
        private String className;
        @ExcelProperty("年级")
        private String grade;
        @ExcelProperty("手机号")
        private String phone;
        @ExcelProperty("学历")
        private String education;
        @ExcelProperty("学生类型")
        private String studentType;
        @ExcelProperty("床位信息")
        private String bedInfo;
    }
}
