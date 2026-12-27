package cn.edu.sdupsl.labor.service;

import cn.dev33.satoken.stp.StpUtil;
import cn.edu.sdupsl.labor.common.api.PageResponse;
import cn.edu.sdupsl.labor.common.enums.LaborType;
import cn.edu.sdupsl.labor.common.enums.RoleType;
import cn.edu.sdupsl.labor.common.exception.BusinessException;
import cn.edu.sdupsl.labor.common.exception.ForbiddenException;
import cn.edu.sdupsl.labor.dto.log.PracticeLogSaveRequest;
import cn.edu.sdupsl.labor.dto.log.StageAppendRequest;
import cn.edu.sdupsl.labor.dto.log.StageUpdateItemDTO;
import cn.edu.sdupsl.labor.entity.ActInternalEvent;
import cn.edu.sdupsl.labor.entity.PracDailyLog;
import cn.edu.sdupsl.labor.entity.SysClass;
import cn.edu.sdupsl.labor.entity.SysSemester;
import cn.edu.sdupsl.labor.entity.SysUser;
import cn.edu.sdupsl.labor.mapper.ActInternalEventMapper;
import cn.edu.sdupsl.labor.mapper.PracDailyLogMapper;
import cn.edu.sdupsl.labor.mapper.SysClassMapper;
import cn.edu.sdupsl.labor.mapper.SysSemesterMapper;
import cn.edu.sdupsl.labor.mapper.SysUserMapper;
import cn.edu.sdupsl.labor.security.ClassScopeHelper;
import cn.edu.sdupsl.labor.security.annotation.TeacherClassScope;
import cn.edu.sdupsl.labor.security.context.UserSessionContext;
import cn.edu.sdupsl.labor.vo.log.PracticeLogVO;
import cn.edu.sdupsl.labor.vo.log.StudentLogOverviewVO;
import cn.edu.sdupsl.labor.vo.log.TeacherLogOverviewVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PracticeLogService {

    private static final DateTimeFormatter STAGE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Set<String> FORBIDDEN_VIDEO_EXTS = Set.of(
            ".mp4", ".mov", ".avi", ".mkv", ".webm", ".flv", ".wmv", ".m4v", ".3gp"
    );

    private final PracDailyLogMapper logMapper;
    private final SysUserMapper userMapper;
    private final SysClassMapper classMapper;
    private final SysSemesterMapper semesterMapper;
    private final ActInternalEventMapper eventMapper;
    private final AdminOrgService adminOrgService;
    private final ClassScopeHelper classScopeHelper;
    private final ObjectMapper objectMapper;

    public PracticeLogService(
            PracDailyLogMapper logMapper,
            SysUserMapper userMapper,
            SysClassMapper classMapper,
            SysSemesterMapper semesterMapper,
            ActInternalEventMapper eventMapper,
            AdminOrgService adminOrgService,
            ClassScopeHelper classScopeHelper,
            ObjectMapper objectMapper) {
        this.logMapper = logMapper;
        this.userMapper = userMapper;
        this.classMapper = classMapper;
        this.semesterMapper = semesterMapper;
        this.eventMapper = eventMapper;
        this.adminOrgService = adminOrgService;
        this.classScopeHelper = classScopeHelper;
        this.objectMapper = objectMapper;
    }

    // =========================================================================
    // 1. 学生端：平时图文实践记录库（新建、分阶段动态追加、编辑、删除、三维统计）
    // =========================================================================

    public StudentLogOverviewVO listStudentLogs(String semesterCode, String laborType) {
        Long studentId = StpUtil.getLoginIdAsLong();
        String effectiveSem = StringUtils.hasText(semesterCode)
                ? semesterCode.trim()
                : adminOrgService.getCurrentSemesterCode();

        // 先查本学期全量日志计算三类劳动概览统计
        List<PracDailyLog> semesterLogs = logMapper.selectList(
                new LambdaQueryWrapper<PracDailyLog>()
                        .eq(PracDailyLog::getStudentId, studentId)
                        .eq(PracDailyLog::getSemesterCode, effectiveSem)
                        .orderByDesc(PracDailyLog::getOccurDate)
                        .orderByDesc(PracDailyLog::getId)
        );

        Map<String, StudentLogOverviewVO.TypeSummary> summaryMap = new LinkedHashMap<>();
        for (LaborType t : LaborType.values()) {
            summaryMap.put(t.name(), new StudentLogOverviewVO.TypeSummary(t.name(), t.getLabel()));
        }
        for (PracDailyLog item : semesterLogs) {
            StudentLogOverviewVO.TypeSummary s = summaryMap.get(item.getLaborType());
            if (s != null) {
                s.setLogCount(s.getLogCount() + 1);
                int wc = item.getWordCount() != null ? item.getWordCount() : 0;
                if (wc > s.getMaxWordCount()) {
                    s.setMaxWordCount(wc);
                }
                s.setTotalImageCount(s.getTotalImageCount() + parseStringList(item.getImageUrls()).size());
            }
        }

        List<PracDailyLog> filtered = semesterLogs;
        if (StringUtils.hasText(laborType)) {
            String targetType = laborType.trim().toUpperCase(Locale.ROOT);
            filtered = semesterLogs.stream()
                    .filter(l -> targetType.equals(l.getLaborType()))
                    .toList();
        }

        StudentLogOverviewVO overview = new StudentLogOverviewVO();
        overview.setSemesterCode(effectiveSem);
        overview.setSummaryByType(summaryMap);
        overview.setLogs(enrichLogs(filtered));
        return overview;
    }

    @Transactional(rollbackFor = Exception.class)
    public PracticeLogVO createLog(PracticeLogSaveRequest req) {
        Long studentId = StpUtil.getLoginIdAsLong();
        SysUser student = userMapper.selectById(studentId);
        if (student == null || student.getClassId() == null) {
            throw new BusinessException("学生账号未绑定有效行政班级");
        }
        String laborType = validateLaborType(req.getLaborType());
        List<String> images = validatePureImages(req.getImageUrls());

        if (req.getLinkedEventId() != null && eventMapper.selectById(req.getLinkedEventId()) == null) {
            throw new BusinessException("关联的校内实践活动不存在");
        }

        String semCode = StringUtils.hasText(req.getSemesterCode())
                ? req.getSemesterCode().trim()
                : adminOrgService.getCurrentSemesterCode();
        String academicYear = resolveAcademicYear(semCode);

        String content = req.getContent().trim();
        PracDailyLog entity = new PracDailyLog();
        entity.setStudentId(studentId);
        entity.setClassId(student.getClassId());
        entity.setAcademicYear(academicYear);
        entity.setSemesterCode(semCode);
        entity.setLinkedEventId(req.getLinkedEventId());
        entity.setLaborType(laborType);
        entity.setTitle(req.getTitle().trim());
        entity.setContent(content);
        entity.setStageUpdates("[]");
        entity.setWordCount(countPureWords(content));
        entity.setImageUrls(toJson(images));
        entity.setOccurDate(req.getOccurDate());
        entity.setLocation(StringUtils.hasText(req.getLocation()) ? req.getLocation().trim() : null);

        logMapper.insert(entity);
        return enrichLogs(List.of(logMapper.selectById(entity.getId()))).get(0);
    }

    /**
     * 分阶段动态追加图文记录；若开启 appendToMainContent，同步合并主正文、去重合并主照片列表并重算纯文字字数
     */
    @Transactional(rollbackFor = Exception.class)
    public PracticeLogVO appendStage(Long logId, StageAppendRequest req) {
        Long studentId = StpUtil.getLoginIdAsLong();
        PracDailyLog existing = logMapper.selectById(logId);
        if (existing == null) {
            throw new BusinessException(404, "实践记录不存在");
        }
        if (!Objects.equals(existing.getStudentId(), studentId)) {
            throw new ForbiddenException("仅允许对本人创建的实践日志追加阶段动态");
        }

        List<String> stageImages = validatePureImages(req.getImages());
        String note = req.getNote().trim();

        List<StageUpdateItemDTO> stages = new ArrayList<>(parseStageUpdates(existing.getStageUpdates()));
        StageUpdateItemDTO newStage = new StageUpdateItemDTO();
        newStage.setStageId(UUID.randomUUID().toString().replace("-", "").substring(0, 12));
        newStage.setCreatedAt(LocalDateTime.now().format(STAGE_TIME_FMT));
        newStage.setNote(note);
        newStage.setImages(stageImages);
        stages.add(newStage);

        existing.setStageUpdates(toJson(stages));

        if (!Boolean.FALSE.equals(req.getAppendToMainContent())) {
            String prevContent = existing.getContent() == null ? "" : existing.getContent().trim();
            String mergedContent = prevContent.isEmpty() ? note : (prevContent + "\n\n" + note);
            existing.setContent(mergedContent);
            existing.setWordCount(countPureWords(mergedContent));

            Set<String> mergedImages = new LinkedHashSet<>(parseStringList(existing.getImageUrls()));
            mergedImages.addAll(stageImages);
            existing.setImageUrls(toJson(new ArrayList<>(mergedImages)));
        }

        logMapper.updateById(existing);
        return enrichLogs(List.of(logMapper.selectById(logId))).get(0);
    }

    @Transactional(rollbackFor = Exception.class)
    public PracticeLogVO updateLog(Long logId, PracticeLogSaveRequest req) {
        Long studentId = StpUtil.getLoginIdAsLong();
        PracDailyLog existing = logMapper.selectById(logId);
        if (existing == null) {
            throw new BusinessException(404, "实践记录不存在");
        }
        if (!Objects.equals(existing.getStudentId(), studentId)) {
            throw new ForbiddenException("无权修改他人的平时实践日志");
        }

        String laborType = validateLaborType(req.getLaborType());
        List<String> images = validatePureImages(req.getImageUrls());
        String content = req.getContent().trim();

        if (StringUtils.hasText(req.getSemesterCode())) {
            String semCode = req.getSemesterCode().trim();
            existing.setSemesterCode(semCode);
            existing.setAcademicYear(resolveAcademicYear(semCode));
        }
        existing.setLinkedEventId(req.getLinkedEventId());
        existing.setLaborType(laborType);
        existing.setTitle(req.getTitle().trim());
        existing.setContent(content);
        existing.setWordCount(countPureWords(content));
        existing.setImageUrls(toJson(images));
        existing.setOccurDate(req.getOccurDate());
        existing.setLocation(StringUtils.hasText(req.getLocation()) ? req.getLocation().trim() : null);

        logMapper.updateById(existing);
        return enrichLogs(List.of(logMapper.selectById(logId))).get(0);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteLog(Long logId) {
        Long studentId = StpUtil.getLoginIdAsLong();
        PracDailyLog existing = logMapper.selectById(logId);
        if (existing == null) {
            throw new BusinessException(404, "实践记录不存在");
        }
        if (!Objects.equals(existing.getStudentId(), studentId)) {
            throw new ForbiddenException("无权删除他人的平时实践日志");
        }
        logMapper.deleteById(logId);
    }

    // =========================================================================
    // 2. 教师端：按所辖班级行级权限审阅平时图文实践动态（挂载 @TeacherClassScope）
    // =========================================================================

    @TeacherClassScope(classIdParam = "classId", semesterParam = "semesterCode")
    public TeacherLogOverviewVO pageTeacherLogs(
            Long classId, String semesterCode, String laborType, String keyword, long page, long size) {
        // 1. 查询当前教师所辖班级（受 TeacherClassDataPermissionHandler 行级自动过滤）
        List<SysClass> allowedClasses = classMapper.selectList(
                new LambdaQueryWrapper<SysClass>().orderByAsc(SysClass::getId)
        );
        List<TeacherLogOverviewVO.ClassLogStat> classStats = new ArrayList<>();

        if (!allowedClasses.isEmpty()) {
            List<Long> allowedIds = allowedClasses.stream().map(SysClass::getId).toList();
            List<SysUser> students = userMapper.selectList(
                    new LambdaQueryWrapper<SysUser>()
                            .eq(SysUser::getRoleType, RoleType.STUDENT.name())
                            .in(SysUser::getClassId, allowedIds)
            );
            Map<Long, Long> totalStuMap = students.stream()
                    .filter(u -> u.getClassId() != null)
                    .collect(Collectors.groupingBy(SysUser::getClassId, Collectors.counting()));

            List<PracDailyLog> semLogs = logMapper.selectList(
                    new LambdaQueryWrapper<PracDailyLog>()
                            .eq(PracDailyLog::getSemesterCode, semesterCode)
                            .in(PracDailyLog::getClassId, allowedIds)
                            .select(PracDailyLog::getId, PracDailyLog::getClassId, PracDailyLog::getStudentId)
            );
            Map<Long, Long> logCountMap = semLogs.stream()
                    .collect(Collectors.groupingBy(PracDailyLog::getClassId, Collectors.counting()));
            Map<Long, Set<Long>> participatedStuMap = semLogs.stream()
                    .collect(Collectors.groupingBy(
                            PracDailyLog::getClassId,
                            Collectors.mapping(PracDailyLog::getStudentId, Collectors.toSet())
                    ));

            for (SysClass sc : allowedClasses) {
                long totalStu = totalStuMap.getOrDefault(sc.getId(), 0L);
                long partStu = participatedStuMap.getOrDefault(sc.getId(), Collections.emptySet()).size();
                TeacherLogOverviewVO.ClassLogStat stat = new TeacherLogOverviewVO.ClassLogStat();
                stat.setClassId(sc.getId());
                stat.setClassName(sc.getClassName());
                stat.setTotalStudents(totalStu);
                stat.setParticipatedStudents(partStu);
                stat.setParticipationRate(totalStu > 0 ? Math.round((partStu * 1000.0) / totalStu) / 10.0 : 0.0);
                stat.setTotalLogs(logCountMap.getOrDefault(sc.getId(), 0L));
                classStats.add(stat);
            }
        }

        // 2. 分页检索所辖班级的学生实践日志
        LambdaQueryWrapper<PracDailyLog> wrapper = new LambdaQueryWrapper<PracDailyLog>()
                .eq(PracDailyLog::getSemesterCode, semesterCode);
        if (classId != null) {
            wrapper.eq(PracDailyLog::getClassId, classId);
        }
        if (StringUtils.hasText(laborType)) {
            wrapper.eq(PracDailyLog::getLaborType, laborType.trim().toUpperCase(Locale.ROOT));
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            List<Long> matchedStuIds = userMapper.selectList(
                    new LambdaQueryWrapper<SysUser>()
                            .eq(SysUser::getRoleType, RoleType.STUDENT.name())
                            .and(w -> w.like(SysUser::getUsername, kw).or().like(SysUser::getRealName, kw))
                            .select(SysUser::getId)
            ).stream().map(SysUser::getId).toList();

            wrapper.and(w -> {
                w.like(PracDailyLog::getTitle, kw);
                if (!matchedStuIds.isEmpty()) {
                    w.or().in(PracDailyLog::getStudentId, matchedStuIds);
                }
            });
        }
        wrapper.orderByDesc(PracDailyLog::getOccurDate).orderByDesc(PracDailyLog::getId);

        Page<PracDailyLog> mpPage = logMapper.selectPage(new Page<>(page, size), wrapper);

        TeacherLogOverviewVO overview = new TeacherLogOverviewVO();
        overview.setSemesterCode(semesterCode);
        overview.setClassStats(classStats);
        overview.setLogs(new PageResponse<>(
                mpPage.getTotal(), mpPage.getCurrent(), mpPage.getSize(), enrichLogs(mpPage.getRecords())
        ));
        return overview;
    }

    /**
     * 教师查看单条学生平时实践日志详情：
     * 显式二次校验目标日志所属 classId 归属当前教师，越权严格返回 HTTP 403。
     */
    public PracticeLogVO getTeacherLogDetail(Long logId) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        PracDailyLog logEntity = logMapper.selectById(logId);
        if (logEntity == null) {
            throw new BusinessException(404, "实践日志记录不存在");
        }
        classScopeHelper.assertCanAccessClass(ctx, logEntity.getClassId(), null);
        return enrichLogs(List.of(logEntity)).get(0);
    }

    // =========================================================================
    // 3. 辅助方法（纯文字字数核算、纯图片链接校验、VO 聚合）
    // =========================================================================

    private List<PracticeLogVO> enrichLogs(List<PracDailyLog> rawList) {
        if (rawList == null || rawList.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> stuIds = rawList.stream().map(PracDailyLog::getStudentId).collect(Collectors.toSet());
        Set<Long> clsIds = rawList.stream().map(PracDailyLog::getClassId).collect(Collectors.toSet());
        Set<Long> evtIds = rawList.stream().map(PracDailyLog::getLinkedEventId)
                .filter(Objects::nonNull).collect(Collectors.toSet());

        Map<Long, SysUser> stuMap = stuIds.isEmpty() ? Collections.emptyMap()
                : userMapper.selectBatchIds(stuIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));
        Map<Long, SysClass> clsMap = clsIds.isEmpty() ? Collections.emptyMap()
                : classMapper.selectBatchIds(clsIds).stream()
                .collect(Collectors.toMap(SysClass::getId, Function.identity()));
        Map<Long, ActInternalEvent> evtMap = evtIds.isEmpty() ? Collections.emptyMap()
                : eventMapper.selectBatchIds(evtIds).stream()
                .collect(Collectors.toMap(ActInternalEvent::getId, Function.identity()));

        List<PracticeLogVO> result = new ArrayList<>(rawList.size());
        for (PracDailyLog l : rawList) {
            PracticeLogVO vo = new PracticeLogVO();
            vo.setId(l.getId());
            vo.setStudentId(l.getStudentId());
            SysUser u = stuMap.get(l.getStudentId());
            if (u != null) {
                vo.setStudentUsername(u.getUsername());
                vo.setStudentName(u.getRealName());
            }
            vo.setClassId(l.getClassId());
            SysClass sc = clsMap.get(l.getClassId());
            if (sc != null) {
                vo.setClassName(sc.getClassName());
            }
            vo.setAcademicYear(l.getAcademicYear());
            vo.setSemesterCode(l.getSemesterCode());
            vo.setLinkedEventId(l.getLinkedEventId());
            if (l.getLinkedEventId() != null && evtMap.containsKey(l.getLinkedEventId())) {
                vo.setLinkedEventTitle(evtMap.get(l.getLinkedEventId()).getTitle());
            }
            vo.setLaborType(l.getLaborType());
            vo.setLaborTypeLabel(LaborType.labelOf(l.getLaborType()));
            vo.setTitle(l.getTitle());
            vo.setContent(l.getContent());
            vo.setStageUpdates(parseStageUpdates(l.getStageUpdates()));
            vo.setWordCount(l.getWordCount());
            vo.setImageUrls(parseStringList(l.getImageUrls()));
            vo.setOccurDate(l.getOccurDate());
            vo.setLocation(l.getLocation());
            vo.setCreatedAt(l.getCreatedAt());
            vo.setUpdatedAt(l.getUpdatedAt());
            result.add(vo);
        }
        return result;
    }

    public static int countPureWords(String text) {
        if (text == null) return 0;
        return text.replaceAll("\\s+", "").length();
    }

    private String validateLaborType(String raw) {
        if (!LaborType.isValid(raw)) {
            throw new BusinessException("劳动分类仅支持 DAILY / SERVICE / PRO");
        }
        return raw.trim().toUpperCase(Locale.ROOT);
    }

    private List<String> validatePureImages(List<String> rawUrls) {
        if (rawUrls == null || rawUrls.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> cleaned = new ArrayList<>();
        for (String url : rawUrls) {
            if (!StringUtils.hasText(url)) continue;
            String trimmed = url.trim();
            String lower = trimmed.toLowerCase(Locale.ROOT);
            int queryIdx = lower.indexOf('?');
            String pathPart = queryIdx >= 0 ? lower.substring(0, queryIdx) : lower;
            for (String videoExt : FORBIDDEN_VIDEO_EXTS) {
                if (pathPart.endsWith(videoExt)) {
                    throw new BusinessException("平台采用纯图文架构，严禁在实践记录中上传视频文件：" + videoExt);
                }
            }
            if (!cleaned.contains(trimmed)) {
                cleaned.add(trimmed);
            }
        }
        return cleaned;
    }

    private String resolveAcademicYear(String semesterCode) {
        SysSemester sem = semesterMapper.selectOne(
                new LambdaQueryWrapper<SysSemester>().eq(SysSemester::getSemesterCode, semesterCode)
        );
        if (sem != null && StringUtils.hasText(sem.getAcademicYear())) {
            return sem.getAcademicYear();
        }
        if (semesterCode != null && semesterCode.length() >= 9) {
            return semesterCode.substring(0, 9);
        }
        return "2026-2027";
    }

    private List<String> parseStringList(String json) {
        if (!StringUtils.hasText(json)) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private List<StageUpdateItemDTO> parseStageUpdates(String json) {
        if (!StringUtils.hasText(json)) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<StageUpdateItemDTO>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            throw new BusinessException("JSON 序列化失败: " + e.getMessage());
        }
    }
}
