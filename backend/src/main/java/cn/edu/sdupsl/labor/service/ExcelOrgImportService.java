package cn.edu.sdupsl.labor.service;

import cn.edu.sdupsl.labor.common.enums.RoleType;
import cn.edu.sdupsl.labor.common.exception.BusinessException;
import cn.edu.sdupsl.labor.dto.excel.StudentExcelRow;
import cn.edu.sdupsl.labor.dto.excel.TeacherBindExcelRow;
import cn.edu.sdupsl.labor.entity.RelTeacherClass;
import cn.edu.sdupsl.labor.entity.SysClass;
import cn.edu.sdupsl.labor.entity.SysDepartment;
import cn.edu.sdupsl.labor.entity.SysSemester;
import cn.edu.sdupsl.labor.entity.SysUser;
import cn.edu.sdupsl.labor.mapper.RelTeacherClassMapper;
import cn.edu.sdupsl.labor.mapper.SysClassMapper;
import cn.edu.sdupsl.labor.mapper.SysDepartmentMapper;
import cn.edu.sdupsl.labor.mapper.SysSemesterMapper;
import cn.edu.sdupsl.labor.mapper.SysUserMapper;
import cn.edu.sdupsl.labor.security.ClassScopeHelper;
import cn.edu.sdupsl.labor.vo.excel.ExcelImportReportVO;
import cn.idev.excel.FastExcel;
import cn.idev.excel.context.AnalysisContext;
import cn.idev.excel.event.AnalysisEventListener;
import cn.idev.excel.write.handler.SheetWriteHandler;
import cn.idev.excel.write.metadata.holder.WriteSheetHolder;
import cn.idev.excel.write.metadata.holder.WriteWorkbookHolder;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.apache.poi.ss.usermodel.DataValidation;
import org.apache.poi.ss.usermodel.DataValidationConstraint;
import org.apache.poi.ss.usermodel.DataValidationHelper;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.InputStream;
import java.io.OutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class ExcelOrgImportService {

    private static final List<DateTimeFormatter> DATE_FORMATTERS = List.of(
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("yyyy/M/d"),
            DateTimeFormatter.ofPattern("yyyy-M-d"),
            DateTimeFormatter.ofPattern("yyyy.M.d")
    );

    private final SysDepartmentMapper sysDepartmentMapper;
    private final SysSemesterMapper sysSemesterMapper;
    private final SysClassMapper sysClassMapper;
    private final SysUserMapper sysUserMapper;
    private final RelTeacherClassMapper relTeacherClassMapper;
    private final PasswordEncoder passwordEncoder;
    private final ClassScopeHelper classScopeHelper;

    public ExcelOrgImportService(
            SysDepartmentMapper sysDepartmentMapper,
            SysSemesterMapper sysSemesterMapper,
            SysClassMapper sysClassMapper,
            SysUserMapper sysUserMapper,
            RelTeacherClassMapper relTeacherClassMapper,
            PasswordEncoder passwordEncoder,
            ClassScopeHelper classScopeHelper) {
        this.sysDepartmentMapper = sysDepartmentMapper;
        this.sysSemesterMapper = sysSemesterMapper;
        this.sysClassMapper = sysClassMapper;
        this.sysUserMapper = sysUserMapper;
        this.relTeacherClassMapper = relTeacherClassMapper;
        this.passwordEncoder = passwordEncoder;
        this.classScopeHelper = classScopeHelper;
    }

    /**
     * 动态生成带下拉提示与标准示例行的 Excel 导入模板
     */
    public void writeTemplate(String type, OutputStream outputStream) {
        List<SysDepartment> depts = sysDepartmentMapper.selectList(
                new LambdaQueryWrapper<SysDepartment>().orderByAsc(SysDepartment::getSortOrder)
        );
        String[] deptNames = depts.isEmpty()
                ? new String[]{"法学院", "民商法学院"}
                : depts.stream().map(SysDepartment::getDeptName).toArray(String[]::new);

        if ("STUDENT".equalsIgnoreCase(type)) {
            List<StudentExcelRow> samples = List.of(
                    new StudentExcelRow("2024010199", "张明浩", deptNames[0], "法学",
                            "2024级法学1班", "2024", "2028-07-01", "13805319901")
            );
            Map<Integer, String[]> dropdowns = new HashMap<>();
            dropdowns.put(2, deptNames); // 第3列：学院名称下拉框

            FastExcel.write(outputStream, StudentExcelRow.class)
                    .registerWriteHandler(new DropdownSheetWriteHandler(dropdowns))
                    .sheet("学生批量导入模板")
                    .doWrite(samples);
            return;
        }

        if ("TEACHER_BIND".equalsIgnoreCase(type)) {
            List<SysSemester> semesters = sysSemesterMapper.selectList(
                    new LambdaQueryWrapper<SysSemester>().orderByDesc(SysSemester::getIsCurrent)
            );
            String[] semCodes = semesters.isEmpty()
                    ? new String[]{"2026-2027-1"}
                    : semesters.stream().map(SysSemester::getSemesterCode).toArray(String[]::new);

            List<TeacherBindExcelRow> samples = List.of(
                    new TeacherBindExcelRow("T2026099", "刘老师", deptNames[0],
                            "13905319901", semCodes[0], "2024级法学1班,2024级法学2班")
            );
            Map<Integer, String[]> dropdowns = new HashMap<>();
            dropdowns.put(2, deptNames); // 第3列：所属学院下拉框
            dropdowns.put(4, semCodes);  // 第5列：学期编码下拉框

            FastExcel.write(outputStream, TeacherBindExcelRow.class)
                    .registerWriteHandler(new DropdownSheetWriteHandler(dropdowns))
                    .sheet("教师及授课班级绑定模板")
                    .doWrite(samples);
            return;
        }

        throw new BusinessException("不支持的模板类型：" + type + "（仅支持 STUDENT 或 TEACHER_BIND）");
    }

    /**
     * 批量导入学生账号及行政班级关联
     *
     * @param inputStream       Excel 输入流
     * @param overwriteExisting 对已存在学号：true=幂等更新学生信息；false=跳过并记录原因
     */
    @Transactional(rollbackFor = Exception.class)
    public ExcelImportReportVO importStudents(InputStream inputStream, boolean overwriteExisting) {
        Map<Integer, StudentExcelRow> indexedRows = readIndexedRows(inputStream, StudentExcelRow.class);
        ExcelImportReportVO report = new ExcelImportReportVO();

        Map<String, SysDepartment> deptByName = new HashMap<>();
        for (SysDepartment d : sysDepartmentMapper.selectList(null)) {
            deptByName.put(d.getDeptName().trim(), d);
        }

        Map<String, SysClass> classByName = new HashMap<>();
        for (SysClass c : sysClassMapper.selectList(null)) {
            classByName.put(c.getClassName().trim(), c);
        }

        Set<String> seenUsernamesInFile = new HashSet<>();
        int total = 0;
        int success = 0;
        int created = 0;
        int updated = 0;

        for (Map.Entry<Integer, StudentExcelRow> entry : indexedRows.entrySet()) {
            int rowNum = entry.getKey();
            StudentExcelRow row = entry.getValue();
            if (isStudentRowBlank(row)) {
                continue;
            }
            total++;

            String username = trimOrNull(row.getUsername());
            String realName = trimOrNull(row.getRealName());
            String deptName = trimOrNull(row.getDeptName());
            String majorName = trimOrNull(row.getMajorName());
            String className = trimOrNull(row.getClassName());
            String enrollYearStr = trimOrNull(row.getEnrollYear());
            String gradDateStr = trimOrNull(row.getGraduationDate());
            String phone = trimOrNull(row.getPhone());

            if (username == null) {
                report.addError(rowNum, "", "学号不能为空");
                continue;
            }
            if (!seenUsernamesInFile.add(username)) {
                report.addError(rowNum, username, "当前Excel文件内学号重复出现");
                continue;
            }
            if (realName == null) {
                report.addError(rowNum, username, "姓名不能为空");
                continue;
            }
            if (deptName == null || !deptByName.containsKey(deptName)) {
                report.addError(rowNum, username, "学院名称不存在：" + (deptName == null ? "(空)" : deptName));
                continue;
            }
            if (className == null) {
                report.addError(rowNum, username, "班级名称不能为空");
                continue;
            }

            SysDepartment dept = deptByName.get(deptName);
            SysClass targetClass = classByName.get(className);

            if (targetClass != null) {
                if (!Objects.equals(targetClass.getDeptId(), dept.getId())) {
                    report.addError(rowNum, username, "班级[" + className + "]所属学院与填写的学院[" + deptName + "]不一致");
                    continue;
                }
            } else {
                // 自动创建尚未录入的新班级（校验专业、入学年份、预计毕业日期）
                if (majorName == null) {
                    report.addError(rowNum, username, "新建班级[" + className + "]时专业名称不能为空");
                    continue;
                }
                Integer enrollYear = parseEnrollYear(enrollYearStr);
                if (enrollYear == null) {
                    report.addError(rowNum, username, "入学年份格式错误（需为4位年份如2024）：" + enrollYearStr);
                    continue;
                }
                LocalDate gradDate = parseLocalDate(gradDateStr);
                if (gradDate == null) {
                    report.addError(rowNum, username, "预计毕业日期格式错误（需为yyyy-MM-dd）：" + gradDateStr);
                    continue;
                }
                SysClass newClass = new SysClass();
                newClass.setDeptId(dept.getId());
                newClass.setMajorName(majorName);
                newClass.setClassName(className);
                newClass.setEnrollYear(enrollYear);
                newClass.setGraduationDate(gradDate);
                newClass.setArchiveExpireDate(gradDate.plusYears(3));
                newClass.setLifecycleStatus(1);
                sysClassMapper.insert(newClass);
                classByName.put(className, newClass);
                targetClass = newClass;
            }

            SysUser existingUser = sysUserMapper.selectOne(
                    new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username)
            );
            if (existingUser == null) {
                String rawPwd = AdminOrgService.buildInitialPassword(RoleType.STUDENT.name(), username);
                SysUser student = new SysUser();
                student.setUsername(username);
                student.setPasswordHash(passwordEncoder.encode(rawPwd));
                student.setRealName(realName);
                student.setRoleType(RoleType.STUDENT.name());
                student.setDeptId(dept.getId());
                student.setClassId(targetClass.getId());
                student.setPhone(phone);
                student.setMustChangePwd(1);
                student.setStatus(1);
                sysUserMapper.insert(student);
                created++;
                success++;
            } else {
                if (!RoleType.STUDENT.name().equals(existingUser.getRoleType())) {
                    report.addError(rowNum, username, "该账号已存在且角色非学生（" + existingUser.getRoleType() + "）");
                    continue;
                }
                if (!overwriteExisting) {
                    report.addError(rowNum, username, "学号已存在，按配置跳过更新");
                    continue;
                }
                existingUser.setRealName(realName);
                existingUser.setDeptId(dept.getId());
                existingUser.setClassId(targetClass.getId());
                if (phone != null) {
                    existingUser.setPhone(phone);
                }
                sysUserMapper.updateById(existingUser);
                updated++;
                success++;
            }
        }

        report.setTotalCount(total);
        report.setSuccessCount(success);
        report.setFailCount(report.getErrorRows().size());
        report.setCreatedCount(created);
        report.setUpdatedCount(updated);
        return report;
    }

    /**
     * 批量导入教师账号及“1名教师-多班级”授课权限绑定关系
     */
    @Transactional(rollbackFor = Exception.class)
    public ExcelImportReportVO importTeacherBindings(InputStream inputStream) {
        Map<Integer, TeacherBindExcelRow> indexedRows = readIndexedRows(inputStream, TeacherBindExcelRow.class);
        ExcelImportReportVO report = new ExcelImportReportVO();

        Map<String, SysDepartment> deptByName = new HashMap<>();
        for (SysDepartment d : sysDepartmentMapper.selectList(null)) {
            deptByName.put(d.getDeptName().trim(), d);
        }

        Set<String> validSemesters = new HashSet<>();
        for (SysSemester s : sysSemesterMapper.selectList(null)) {
            validSemesters.add(s.getSemesterCode().trim());
        }

        Map<String, SysClass> classByName = new HashMap<>();
        for (SysClass c : sysClassMapper.selectList(null)) {
            classByName.put(c.getClassName().trim(), c);
        }

        Set<String> seenTeacherSemKeys = new HashSet<>();
        Set<Long> touchedTeacherIds = new LinkedHashSet<>();

        int total = 0;
        int success = 0;
        int created = 0;
        int updated = 0;

        for (Map.Entry<Integer, TeacherBindExcelRow> entry : indexedRows.entrySet()) {
            int rowNum = entry.getKey();
            TeacherBindExcelRow row = entry.getValue();
            if (isTeacherRowBlank(row)) {
                continue;
            }
            total++;

            String username = trimOrNull(row.getUsername());
            String realName = trimOrNull(row.getRealName());
            String deptName = trimOrNull(row.getDeptName());
            String phone = trimOrNull(row.getPhone());
            String semesterCode = trimOrNull(row.getSemesterCode());
            String classNamesRaw = trimOrNull(row.getClassNames());

            if (username == null) {
                report.addError(rowNum, "", "教师工号不能为空");
                continue;
            }
            if (realName == null) {
                report.addError(rowNum, username, "教师姓名不能为空");
                continue;
            }
            if (deptName == null || !deptByName.containsKey(deptName)) {
                report.addError(rowNum, username, "所属学院不存在：" + (deptName == null ? "(空)" : deptName));
                continue;
            }
            if (semesterCode == null || !validSemesters.contains(semesterCode)) {
                report.addError(rowNum, username, "学期编码不存在：" + (semesterCode == null ? "(空)" : semesterCode));
                continue;
            }
            if (classNamesRaw == null) {
                report.addError(rowNum, username, "授课班级名称不能为空");
                continue;
            }

            String fileUniqueKey = username + "::" + semesterCode;
            if (!seenTeacherSemKeys.add(fileUniqueKey)) {
                report.addError(rowNum, username, "同一文件内工号[" + username + "]在学期[" + semesterCode + "]重复配置，请合并逗号分隔班级");
                continue;
            }

            // 支持英文逗号、中文逗号、分号、顿号分隔多个班级
            String[] splitNames = classNamesRaw.split("[,，;；、]+");
            List<SysClass> targetClasses = new ArrayList<>();
            List<String> missingClassNames = new ArrayList<>();
            Set<Long> dedupClassIds = new LinkedHashSet<>();

            for (String rawName : splitNames) {
                String cname = rawName.trim();
                if (cname.isEmpty()) {
                    continue;
                }
                SysClass c = classByName.get(cname);
                if (c == null) {
                    missingClassNames.add(cname);
                } else if (dedupClassIds.add(c.getId())) {
                    targetClasses.add(c);
                }
            }

            if (!missingClassNames.isEmpty()) {
                report.addError(rowNum, username, "授课班级不存在：" + String.join("、", missingClassNames));
                continue;
            }
            if (targetClasses.isEmpty()) {
                report.addError(rowNum, username, "未解析到有效的授课班级名称");
                continue;
            }

            SysDepartment dept = deptByName.get(deptName);
            SysUser teacher = sysUserMapper.selectOne(
                    new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username)
            );
            if (teacher == null) {
                String rawPwd = AdminOrgService.buildInitialPassword(RoleType.TEACHER.name(), username);
                teacher = new SysUser();
                teacher.setUsername(username);
                teacher.setPasswordHash(passwordEncoder.encode(rawPwd));
                teacher.setRealName(realName);
                teacher.setRoleType(RoleType.TEACHER.name());
                teacher.setDeptId(dept.getId());
                teacher.setPhone(phone);
                teacher.setMustChangePwd(1);
                teacher.setStatus(1);
                sysUserMapper.insert(teacher);
                created++;
            } else {
                if (!RoleType.TEACHER.name().equals(teacher.getRoleType())) {
                    report.addError(rowNum, username, "该工号已存在且角色非教师（" + teacher.getRoleType() + "）");
                    continue;
                }
                teacher.setRealName(realName);
                teacher.setDeptId(dept.getId());
                if (phone != null) {
                    teacher.setPhone(phone);
                }
                sysUserMapper.updateById(teacher);
                updated++;
            }

            // 幂等建立 rel_teacher_class 绑定关系
            for (SysClass sc : targetClasses) {
                RelTeacherClass existingRel = relTeacherClassMapper.selectOne(
                        new LambdaQueryWrapper<RelTeacherClass>()
                                .eq(RelTeacherClass::getTeacherId, teacher.getId())
                                .eq(RelTeacherClass::getClassId, sc.getId())
                                .eq(RelTeacherClass::getSemesterCode, semesterCode)
                );
                if (existingRel == null) {
                    RelTeacherClass rel = new RelTeacherClass();
                    rel.setTeacherId(teacher.getId());
                    rel.setClassId(sc.getId());
                    rel.setSemesterCode(semesterCode);
                    rel.setIsActive(1);
                    relTeacherClassMapper.insert(rel);
                } else if (!Objects.equals(existingRel.getIsActive(), 1)) {
                    existingRel.setIsActive(1);
                    relTeacherClassMapper.updateById(existingRel);
                }
            }

            touchedTeacherIds.add(teacher.getId());
            success++;
        }

        for (Long tid : touchedTeacherIds) {
            classScopeHelper.refreshTeacherSessionCache(tid);
        }

        report.setTotalCount(total);
        report.setSuccessCount(success);
        report.setFailCount(report.getErrorRows().size());
        report.setCreatedCount(created);
        report.setUpdatedCount(updated);
        return report;
    }

    private <T> Map<Integer, T> readIndexedRows(InputStream inputStream, Class<T> clazz) {
        Map<Integer, T> rows = new LinkedHashMap<>();
        try {
            FastExcel.read(inputStream, clazz, new AnalysisEventListener<T>() {
                @Override
                public void invoke(T data, AnalysisContext context) {
                    int excelRowNum = context.readRowHolder().getRowIndex() + 1;
                    rows.put(excelRowNum, data);
                }

                @Override
                public void doAfterAllAnalysed(AnalysisContext context) {
                }
            }).sheet().doRead();
        } catch (Exception e) {
            throw new BusinessException("解析 Excel 文件失败，请确认使用标准 .xlsx 模板：" + e.getMessage());
        }
        return rows;
    }

    private boolean isStudentRowBlank(StudentExcelRow r) {
        return r == null || (!StringUtils.hasText(r.getUsername())
                && !StringUtils.hasText(r.getRealName())
                && !StringUtils.hasText(r.getClassName()));
    }

    private boolean isTeacherRowBlank(TeacherBindExcelRow r) {
        return r == null || (!StringUtils.hasText(r.getUsername())
                && !StringUtils.hasText(r.getRealName())
                && !StringUtils.hasText(r.getClassNames()));
    }

    private String trimOrNull(String val) {
        if (!StringUtils.hasText(val)) {
            return null;
        }
        return val.trim();
    }

    private Integer parseEnrollYear(String str) {
        if (str == null) {
            return null;
        }
        try {
            // 兼容 Excel 数字可能被读取为 "2024.0"
            String cleaned = str.endsWith(".0") ? str.substring(0, str.length() - 2) : str;
            int year = Integer.parseInt(cleaned);
            return (year >= 2000 && year <= 2100) ? year : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private LocalDate parseLocalDate(String str) {
        if (str == null) {
            return null;
        }
        for (DateTimeFormatter fmt : DATE_FORMATTERS) {
            try {
                return LocalDate.parse(str, fmt);
            } catch (DateTimeParseException ignored) {
            }
        }
        return null;
    }

    /**
     * 为模板列添加下拉数据有效性提示
     */
    private static class DropdownSheetWriteHandler implements SheetWriteHandler {

        private final Map<Integer, String[]> colDropdownMap;

        DropdownSheetWriteHandler(Map<Integer, String[]> colDropdownMap) {
            this.colDropdownMap = colDropdownMap;
        }

        @Override
        public void afterSheetCreate(WriteWorkbookHolder writeWorkbookHolder, WriteSheetHolder writeSheetHolder) {
            Sheet sheet = writeSheetHolder.getSheet();
            DataValidationHelper helper = sheet.getDataValidationHelper();
            for (Map.Entry<Integer, String[]> entry : colDropdownMap.entrySet()) {
                String[] options = entry.getValue();
                if (options == null || options.length == 0) {
                    continue;
                }
                CellRangeAddressList addressList = new CellRangeAddressList(1, 500, entry.getKey(), entry.getKey());
                DataValidationConstraint constraint = helper.createExplicitListConstraint(options);
                DataValidation validation = helper.createValidation(constraint, addressList);
                validation.setShowErrorBox(true);
                sheet.addValidationData(validation);
            }
        }
    }
}
