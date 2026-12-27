package cn.edu.sdupsl.labor.service;

import cn.edu.sdupsl.labor.common.enums.RoleType;
import cn.edu.sdupsl.labor.common.exception.BusinessException;
import cn.edu.sdupsl.labor.common.exception.ForbiddenException;
import cn.edu.sdupsl.labor.dto.handbook.HandbookGradeRequest;
import cn.edu.sdupsl.labor.dto.handbook.HandbookReturnRequest;
import cn.edu.sdupsl.labor.entity.EvalGrade;
import cn.edu.sdupsl.labor.entity.EvalHandbook;
import cn.edu.sdupsl.labor.entity.SysClass;
import cn.edu.sdupsl.labor.entity.SysUser;
import cn.edu.sdupsl.labor.mapper.EvalGradeMapper;
import cn.edu.sdupsl.labor.mapper.EvalHandbookMapper;
import cn.edu.sdupsl.labor.mapper.SysClassMapper;
import cn.edu.sdupsl.labor.mapper.SysUserMapper;
import cn.edu.sdupsl.labor.security.ClassScopeHelper;
import cn.edu.sdupsl.labor.security.annotation.TeacherClassScope;
import cn.edu.sdupsl.labor.security.context.UserSessionContext;
import cn.edu.sdupsl.labor.vo.handbook.HandbookDetailVO;
import cn.idev.excel.FastExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 第四阶段（M4）教师分屏实时评分、退回修改与全班评价手册+成绩单 ZIP 一键打包服务
 */
@Service
public class HandbookGradingService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal MAX_THEORY = new BigDecimal("30.0");
    private static final BigDecimal MAX_DAILY = new BigDecimal("10.0");
    private static final BigDecimal MAX_SERVICE = new BigDecimal("10.0");
    private static final BigDecimal MAX_PRO = new BigDecimal("30.0");
    private static final BigDecimal MAX_VALUE_ADDED = new BigDecimal("20.0");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final EvalHandbookMapper handbookMapper;
    private final EvalGradeMapper gradeMapper;
    private final SysClassMapper classMapper;
    private final SysUserMapper userMapper;
    private final ClassScopeHelper classScopeHelper;
    private final HandbookService handbookService;
    private final HandbookExportService handbookExportService;
    private final ObjectMapper objectMapper;

    public HandbookGradingService(
            EvalHandbookMapper handbookMapper,
            EvalGradeMapper gradeMapper,
            SysClassMapper classMapper,
            SysUserMapper userMapper,
            ClassScopeHelper classScopeHelper,
            HandbookService handbookService,
            HandbookExportService handbookExportService,
            ObjectMapper objectMapper) {
        this.handbookMapper = handbookMapper;
        this.gradeMapper = gradeMapper;
        this.classMapper = classMapper;
        this.userMapper = userMapper;
        this.classScopeHelper = classScopeHelper;
        this.handbookService = handbookService;
        this.handbookExportService = handbookExportService;
        this.objectMapper = objectMapper;
    }

    // =========================================================================
    // 1. 五维分项实时打分（30 + 10 + 10 + 30 + 20 = 100分）
    // =========================================================================

    @Transactional(rollbackFor = Exception.class)
    public HandbookDetailVO gradeHandbook(Long handbookId, HandbookGradeRequest req) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        EvalHandbook hb = handbookMapper.selectById(handbookId);
        if (hb == null) {
            throw new BusinessException(404, "目标评价手册不存在");
        }
        // 严格校验教师授课班级隔离
        classScopeHelper.assertCanAccessClass(ctx, hb.getClassId(), hb.getSemesterCode());
        // 毕业封存班级禁止修改评分
        assertClassIsActiveForGrading(hb.getClassId());

        Integer st = hb.getSubmitStatus();
        if (!Objects.equals(st, 1) && !Objects.equals(st, 3)) {
            throw new BusinessException("当前手册状态为【" + HandbookService.statusLabelOf(st)
                    + "】，仅允许对“待批阅”或“已评分”的手册进行评分");
        }

        BigDecimal theory = validateScore("理论学习", req.getScoreTheory(), MAX_THEORY);
        BigDecimal daily = validateScore("日常劳动", req.getScoreDaily(), MAX_DAILY);
        BigDecimal service = validateScore("服务劳动", req.getScoreService(), MAX_SERVICE);
        BigDecimal pro = validateScore("专业劳动", req.getScorePro(), MAX_PRO);
        BigDecimal valueAdded = validateScore("个人增值评价", req.getScoreValueAdded(), MAX_VALUE_ADDED);

        BigDecimal practiceSum = daily.add(service).add(pro).setScale(1, RoundingMode.HALF_UP);
        BigDecimal total = theory.add(practiceSum).add(valueAdded).setScale(1, RoundingMode.HALF_UP);

        String overallComment = StringUtils.hasText(req.getOverallComment())
                ? req.getOverallComment().trim() : null;
        if (overallComment != null && overallComment.length() > 1000) {
            throw new BusinessException("教师总评寄语长度不能超过 1000 字");
        }

        String sectionCommentsJson = null;
        if (req.getSectionComments() != null && !req.getSectionComments().isEmpty()) {
            try {
                sectionCommentsJson = objectMapper.writeValueAsString(req.getSectionComments());
            } catch (Exception e) {
                throw new BusinessException("分项评语序列化失败");
            }
        }

        LocalDateTime now = LocalDateTime.now();
        EvalGrade existingGrade = gradeMapper.selectOne(
                new LambdaQueryWrapper<EvalGrade>().eq(EvalGrade::getHandbookId, handbookId)
        );
        if (existingGrade == null) {
            EvalGrade g = new EvalGrade();
            g.setHandbookId(handbookId);
            g.setTeacherId(ctx.getUserId());
            g.setScoreTheory(theory);
            g.setScoreDaily(daily);
            g.setScoreService(service);
            g.setScorePro(pro);
            g.setScoreValueAdded(valueAdded);
            g.setScorePracticeSum(practiceSum);
            g.setScoreTotal(total);
            g.setSectionComments(sectionCommentsJson);
            g.setOverallComment(overallComment);
            g.setGradedAt(now);
            gradeMapper.insert(g);
        } else {
            existingGrade.setTeacherId(ctx.getUserId());
            existingGrade.setScoreTheory(theory);
            existingGrade.setScoreDaily(daily);
            existingGrade.setScoreService(service);
            existingGrade.setScorePro(pro);
            existingGrade.setScoreValueAdded(valueAdded);
            existingGrade.setScorePracticeSum(practiceSum);
            existingGrade.setScoreTotal(total);
            existingGrade.setSectionComments(sectionCommentsJson);
            existingGrade.setOverallComment(overallComment);
            existingGrade.setGradedAt(now);
            gradeMapper.updateById(existingGrade);
        }

        // 显式置空 return_reason，将状态更新为 3-已评分
        handbookMapper.update(null, new LambdaUpdateWrapper<EvalHandbook>()
                .eq(EvalHandbook::getId, handbookId)
                .set(EvalHandbook::getSubmitStatus, 3)
                .set(EvalHandbook::getReturnReason, null));

        return handbookService.getAuthorizedHandbookDetail(handbookId);
    }

    // =========================================================================
    // 2. 退回补充修改（解锁学生编辑权限）
    // =========================================================================

    @Transactional(rollbackFor = Exception.class)
    public HandbookDetailVO returnHandbook(Long handbookId, HandbookReturnRequest req) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        EvalHandbook hb = handbookMapper.selectById(handbookId);
        if (hb == null) {
            throw new BusinessException(404, "目标评价手册不存在");
        }
        classScopeHelper.assertCanAccessClass(ctx, hb.getClassId(), hb.getSemesterCode());
        assertClassIsActiveForGrading(hb.getClassId());

        Integer st = hb.getSubmitStatus();
        if (!Objects.equals(st, 1) && !Objects.equals(st, 3)) {
            throw new BusinessException("当前手册状态为【" + HandbookService.statusLabelOf(st)
                    + "】，仅允许退回“待批阅”或“已评分”的手册");
        }

        String reason = req.getReturnReason().trim();
        if (reason.length() > 500) {
            throw new BusinessException("退回原因不能超过 500 字");
        }

        handbookMapper.update(null, new LambdaUpdateWrapper<EvalHandbook>()
                .eq(EvalHandbook::getId, handbookId)
                .set(EvalHandbook::getSubmitStatus, 2)
                .set(EvalHandbook::getReturnReason, reason));

        return handbookService.getAuthorizedHandbookDetail(handbookId);
    }

    // =========================================================================
    // 3. 按班级一键打包导出：全班成绩汇总 Excel + 全班标准 Word 手册 (.zip)
    // =========================================================================

    public record BatchZipMeta(String className, String semesterCode, String zipFileName) {}

    @TeacherClassScope(classIdParam = "classId", semesterParam = "semesterCode")
    public BatchZipMeta resolveBatchExportMeta(Long classId, String semesterCode) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        classScopeHelper.assertCanAccessClass(ctx, classId, semesterCode);
        SysClass sc = classMapper.selectById(classId);
        if (sc == null) {
            throw new BusinessException(404, "目标行政班级不存在");
        }
        String safeClass = sanitizeZipName(sc.getClassName());
        String zipName = safeClass + "_" + semesterCode + "_评价手册与成绩归档包.zip";
        return new BatchZipMeta(sc.getClassName(), semesterCode, zipName);
    }

    @TeacherClassScope(classIdParam = "classId", semesterParam = "semesterCode")
    public void writeClassBatchExportZip(Long classId, String semesterCode, OutputStream outputStream) throws IOException {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        classScopeHelper.assertCanAccessClass(ctx, classId, semesterCode);

        SysClass sc = classMapper.selectById(classId);
        if (sc == null) {
            throw new BusinessException(404, "目标行政班级不存在");
        }

        List<SysUser> students = userMapper.selectList(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getRoleType, RoleType.STUDENT.name())
                        .eq(SysUser::getClassId, classId)
                        .orderByAsc(SysUser::getUsername)
        );

        List<EvalHandbook> handbooks = handbookMapper.selectList(
                new LambdaQueryWrapper<EvalHandbook>()
                        .eq(EvalHandbook::getClassId, classId)
                        .eq(EvalHandbook::getSemesterCode, semesterCode)
        );
        Map<Long, EvalHandbook> hbByStuId = handbooks.stream()
                .collect(Collectors.toMap(EvalHandbook::getStudentId, Function.identity(), (a, b) -> a));

        Set<Long> hbIds = handbooks.stream().map(EvalHandbook::getId).collect(Collectors.toSet());
        Map<Long, EvalGrade> gradeByHbId = hbIds.isEmpty() ? Collections.emptyMap()
                : gradeMapper.selectList(
                        new LambdaQueryWrapper<EvalGrade>().in(EvalGrade::getHandbookId, hbIds)
                ).stream().collect(Collectors.toMap(EvalGrade::getHandbookId, Function.identity(), (a, b) -> a));

        // 1. 生成全班成绩单 Excel 字节数组
        byte[] excelBytes = buildClassGradeSheetExcel(students, hbByStuId, gradeByHbId);
        String safeClassName = sanitizeZipName(sc.getClassName());
        String excelEntryName = safeClassName + "_" + semesterCode + "_劳动修养总评成绩单.xlsx";

        // 2. 流式写入 ZIP：根目录放成绩单 Excel，学生评价手册Word/ 目录放各生标准 .docx
        Set<String> usedEntries = new HashSet<>();
        try (ZipOutputStream zos = new ZipOutputStream(outputStream)) {
            zos.putNextEntry(new ZipEntry(excelEntryName));
            zos.write(excelBytes);
            zos.closeEntry();
            usedEntries.add(excelEntryName);

            for (SysUser stu : students) {
                EvalHandbook hb = hbByStuId.get(stu.getId());
                if (hb == null) {
                    continue;
                }
                HandbookExportService.DownloadableDocx downloadable = handbookExportService.downloadDocx(hb.getId());
                if (downloadable.bytes() == null || downloadable.bytes().length == 0) {
                    continue;
                }
                String baseName = sanitizeZipName(stu.getUsername()) + "_"
                        + sanitizeZipName(stu.getRealName()) + "_劳动修养评价手册.docx";
                String entryPath = ensureUniqueEntry("学生评价手册Word/" + baseName, usedEntries);
                zos.putNextEntry(new ZipEntry(entryPath));
                zos.write(downloadable.bytes());
                zos.closeEntry();
            }
            zos.finish();
        }
    }

    private byte[] buildClassGradeSheetExcel(
            List<SysUser> students,
            Map<Long, EvalHandbook> hbByStuId,
            Map<Long, EvalGrade> gradeByHbId) {

        List<List<String>> head = List.of(
                List.of("序号"),
                List.of("学号"),
                List.of("姓名"),
                List.of("手册状态"),
                List.of("理论学习(30)"),
                List.of("日常劳动(10)"),
                List.of("服务劳动(10)"),
                List.of("专业劳动(30)"),
                List.of("劳动实践小计(50)"),
                List.of("个人增值(20)"),
                List.of("总评总分(100)"),
                List.of("教师总评寄语"),
                List.of("批阅时间")
        );

        List<List<Object>> rows = new ArrayList<>(students.size());
        int seq = 1;
        for (SysUser stu : students) {
            EvalHandbook hb = hbByStuId.get(stu.getId());
            EvalGrade grade = hb != null ? gradeByHbId.get(hb.getId()) : null;
            int status = hb == null ? -1 : (hb.getSubmitStatus() == null ? 0 : hb.getSubmitStatus());

            List<Object> row = new ArrayList<>(13);
            row.add(seq++);
            row.add(stu.getUsername());
            row.add(stu.getRealName());
            row.add(HandbookService.statusLabelOf(status));
            if (grade != null) {
                row.add(formatDecimal(grade.getScoreTheory()));
                row.add(formatDecimal(grade.getScoreDaily()));
                row.add(formatDecimal(grade.getScoreService()));
                row.add(formatDecimal(grade.getScorePro()));
                row.add(formatDecimal(grade.getScorePracticeSum()));
                row.add(formatDecimal(grade.getScoreValueAdded()));
                row.add(formatDecimal(grade.getScoreTotal()));
                row.add(grade.getOverallComment() != null ? grade.getOverallComment() : "");
                row.add(grade.getGradedAt() != null ? grade.getGradedAt().format(DT_FMT) : "");
            } else {
                row.add("");
                row.add("");
                row.add("");
                row.add("");
                row.add("");
                row.add("");
                row.add("");
                row.add("");
                row.add("");
            }
            rows.add(row);
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        FastExcel.write(baos)
                .head(head)
                .sheet("劳动修养总评成绩单")
                .doWrite(rows);
        return baos.toByteArray();
    }

    private BigDecimal validateScore(String label, BigDecimal val, BigDecimal max) {
        if (val == null) {
            throw new BusinessException(label + "得分不能为空");
        }
        if (val.compareTo(ZERO) < 0 || val.compareTo(max) > 0) {
            throw new BusinessException(label + "得分必须在 0 ~ " + max.stripTrailingZeros().toPlainString() + " 分之间");
        }
        // 允许 0.5 步长（即 val * 2 为整数）
        BigDecimal doubled = val.multiply(BigDecimal.valueOf(2));
        if (doubled.stripTrailingZeros().scale() > 0) {
            throw new BusinessException(label + "得分仅支持 0.5 分步长精度");
        }
        return val.setScale(1, RoundingMode.HALF_UP);
    }

    private void assertClassIsActiveForGrading(Long classId) {
        SysClass sc = classMapper.selectById(classId);
        if (sc != null && !Objects.equals(sc.getLifecycleStatus(), 1)) {
            throw new ForbiddenException("当前班级档案已毕业封存，仅支持只读查阅与导出，禁止修改评分或退回");
        }
    }

    private String formatDecimal(BigDecimal d) {
        return d == null ? "" : d.setScale(1, RoundingMode.HALF_UP).toPlainString();
    }

    private String sanitizeZipName(String raw) {
        if (!StringUtils.hasText(raw)) return "file";
        return raw.trim().replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    private String ensureUniqueEntry(String candidate, Set<String> used) {
        if (used.add(candidate)) {
            return candidate;
        }
        int dot = candidate.lastIndexOf('.');
        String prefix = dot > 0 ? candidate.substring(0, dot) : candidate;
        String suffix = dot > 0 ? candidate.substring(dot) : "";
        int i = 2;
        while (!used.add(prefix + "_" + i + suffix)) {
            i++;
        }
        return prefix + "_" + i + suffix;
    }
}
