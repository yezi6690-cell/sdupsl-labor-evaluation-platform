package cn.edu.sdupsl.labor.service;

import cn.dev33.satoken.stp.StpUtil;
import cn.edu.sdupsl.labor.common.api.PageResponse;
import cn.edu.sdupsl.labor.common.enums.RoleType;
import cn.edu.sdupsl.labor.common.exception.BusinessException;
import cn.edu.sdupsl.labor.common.exception.ForbiddenException;
import cn.edu.sdupsl.labor.common.exception.ValidationDetailsException;
import cn.edu.sdupsl.labor.dto.handbook.HandbookDraftSaveRequest;
import cn.edu.sdupsl.labor.dto.handbook.ImportLogToHandbookRequest;
import cn.edu.sdupsl.labor.dto.handbook.ProImageAnchorDTO;
import cn.edu.sdupsl.labor.dto.handbook.ValueAddedItemDTO;
import cn.edu.sdupsl.labor.entity.EvalGrade;
import cn.edu.sdupsl.labor.entity.EvalHandbook;
import cn.edu.sdupsl.labor.entity.EvalValueAdded;
import cn.edu.sdupsl.labor.entity.PracDailyLog;
import cn.edu.sdupsl.labor.entity.SysClass;
import cn.edu.sdupsl.labor.entity.SysDepartment;
import cn.edu.sdupsl.labor.entity.SysSemester;
import cn.edu.sdupsl.labor.entity.SysUser;
import cn.edu.sdupsl.labor.mapper.EvalGradeMapper;
import cn.edu.sdupsl.labor.mapper.EvalHandbookMapper;
import cn.edu.sdupsl.labor.mapper.EvalValueAddedMapper;
import cn.edu.sdupsl.labor.mapper.PracDailyLogMapper;
import cn.edu.sdupsl.labor.mapper.SysClassMapper;
import cn.edu.sdupsl.labor.mapper.SysDepartmentMapper;
import cn.edu.sdupsl.labor.mapper.SysSemesterMapper;
import cn.edu.sdupsl.labor.mapper.SysUserMapper;
import cn.edu.sdupsl.labor.security.ClassScopeHelper;
import cn.edu.sdupsl.labor.security.annotation.TeacherClassScope;
import cn.edu.sdupsl.labor.security.context.UserSessionContext;
import cn.edu.sdupsl.labor.vo.handbook.HandbookDetailVO;
import cn.edu.sdupsl.labor.vo.handbook.HandbookViolationVO;
import cn.edu.sdupsl.labor.vo.handbook.TeacherHandbookListVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class HandbookService {

    private static final Set<String> VALID_VA_CATEGORIES = Set.of("HONOR", "CERT", "WORK");
    private static final List<String> FORBIDDEN_SAMPLE_MARKERS = List.of("以上内容仅供参考", "请删除示例内容");
    private static final Set<String> FORBIDDEN_VIDEO_EXTS = Set.of(
            ".mp4", ".mov", ".avi", ".mkv", ".webm", ".flv", ".wmv", ".m4v", ".3gp"
    );

    private final EvalHandbookMapper handbookMapper;
    private final EvalValueAddedMapper valueAddedMapper;
    private final EvalGradeMapper gradeMapper;
    private final PracDailyLogMapper dailyLogMapper;
    private final SysUserMapper userMapper;
    private final SysClassMapper classMapper;
    private final SysDepartmentMapper departmentMapper;
    private final SysSemesterMapper semesterMapper;
    private final ClassScopeHelper classScopeHelper;
    private final ChinesePunctuationNormalizer punctuationNormalizer;
    private final ObjectMapper objectMapper;

    public HandbookService(
            EvalHandbookMapper handbookMapper,
            EvalValueAddedMapper valueAddedMapper,
            EvalGradeMapper gradeMapper,
            PracDailyLogMapper dailyLogMapper,
            SysUserMapper userMapper,
            SysClassMapper classMapper,
            SysDepartmentMapper departmentMapper,
            SysSemesterMapper semesterMapper,
            ClassScopeHelper classScopeHelper,
            ChinesePunctuationNormalizer punctuationNormalizer,
            ObjectMapper objectMapper) {
        this.handbookMapper = handbookMapper;
        this.valueAddedMapper = valueAddedMapper;
        this.gradeMapper = gradeMapper;
        this.dailyLogMapper = dailyLogMapper;
        this.userMapper = userMapper;
        this.classMapper = classMapper;
        this.departmentMapper = departmentMapper;
        this.semesterMapper = semesterMapper;
        this.classScopeHelper = classScopeHelper;
        this.punctuationNormalizer = punctuationNormalizer;
        this.objectMapper = objectMapper;
    }

    // =========================================================================
    // 1. 学生端：懒加载获取手册、保存草稿、平时日志一键导入、正式提交、撤回
    // =========================================================================

    public HandbookDetailVO getStudentHandbook(String semesterCode) {
        Long studentId = StpUtil.getLoginIdAsLong();
        SysUser student = userMapper.selectById(studentId);
        if (student == null || student.getClassId() == null) {
            throw new BusinessException("学生档案缺少有效行政班级信息");
        }
        String semCode = semesterCode.trim();
        EvalHandbook entity = handbookMapper.selectOne(
                new LambdaQueryWrapper<EvalHandbook>()
                        .eq(EvalHandbook::getStudentId, studentId)
                        .eq(EvalHandbook::getSemesterCode, semCode)
        );
        return buildHandbookDetailVO(entity, student, semCode);
    }

    @Transactional(rollbackFor = Exception.class)
    public HandbookDetailVO saveDraft(String semesterCode, HandbookDraftSaveRequest req) {
        Long studentId = StpUtil.getLoginIdAsLong();
        SysUser student = userMapper.selectById(studentId);
        if (student == null || student.getClassId() == null) {
            throw new BusinessException("学生档案缺少有效行政班级信息");
        }
        String semCode = semesterCode.trim();
        EvalHandbook existing = handbookMapper.selectOne(
                new LambdaQueryWrapper<EvalHandbook>()
                        .eq(EvalHandbook::getStudentId, studentId)
                        .eq(EvalHandbook::getSemesterCode, semCode)
        );
        if (existing != null && !isEditableStatus(existing.getSubmitStatus())) {
            throw new BusinessException("当前手册状态为【" + statusLabelOf(existing.getSubmitStatus()) + "】，不可修改内容");
        }

        // 草稿校验：零视频URL + 个人增值严格 <= 10项
        assertNoVideoUrl(req.getTheoryScreenshotUrl());
        List<String> dailyImgs = sanitizeImageUrls(req.getDailyImages());
        List<String> serviceImgs = sanitizeImageUrls(req.getServiceImages());
        List<ProImageAnchorDTO> proImgs = sanitizeProImages(req.getProImages());
        List<ValueAddedItemDTO> vaItems = req.getValueAddedItems() != null
                ? req.getValueAddedItems() : Collections.emptyList();
        if (vaItems.size() > 10) {
            throw new BusinessException("个人增值评价三类合计上限为 10 项，当前提交了 " + vaItems.size() + " 项");
        }
        for (ValueAddedItemDTO va : vaItems) {
            if (va == null || !VALID_VA_CATEGORIES.contains(normalizeUpper(va.getCategory()))) {
                throw new BusinessException("个人增值评价分类仅支持 HONOR / CERT / WORK");
            }
            List<String> proofs = sanitizeImageUrls(va.getProofImages());
            if (proofs.size() > 3) {
                throw new BusinessException("每条个人增值评价证明扫描件上限为 3 张");
            }
            va.setCategory(normalizeUpper(va.getCategory()));
            va.setProofImages(proofs);
        }

        EvalHandbook target = existing != null ? existing : new EvalHandbook();
        target.setStudentId(studentId);
        target.setClassId(student.getClassId());
        target.setSemesterCode(semCode);
        if (existing == null) {
            target.setSubmitStatus(0);
        }

        target.setTheoryFinished(req.getTheoryFinished());
        target.setTheoryScreenshotUrl(trimOrNull(req.getTheoryScreenshotUrl()));
        target.setTheoryEssay(req.getTheoryEssay());

        target.setDailySourceLogId(req.getDailySourceLogId());
        target.setDailyTitle(trimOrNull(req.getDailyTitle()));
        target.setDailyEssay(req.getDailyEssay());
        target.setDailyImages(toJson(dailyImgs));

        target.setServiceSourceLogId(req.getServiceSourceLogId());
        target.setServiceTitle(trimOrNull(req.getServiceTitle()));
        target.setServiceEssay(req.getServiceEssay());
        target.setServiceImages(toJson(serviceImgs));

        target.setProSourceLogId(req.getProSourceLogId());
        target.setProStoryTitle(trimOrNull(req.getProStoryTitle()));
        target.setProStoryEssay(req.getProStoryEssay());
        target.setProImages(toJson(proImgs));

        if (existing == null) {
            handbookMapper.insert(target);
        } else {
            handbookMapper.updateById(target);
        }

        // 幂等替换 eval_value_added 明细
        valueAddedMapper.delete(
                new LambdaQueryWrapper<EvalValueAdded>().eq(EvalValueAdded::getHandbookId, target.getId())
        );
        int sortIdx = 1;
        for (ValueAddedItemDTO va : vaItems) {
            EvalValueAdded row = new EvalValueAdded();
            row.setHandbookId(target.getId());
            row.setStudentId(studentId);
            row.setCategory(va.getCategory());
            row.setItemTitle(va.getItemTitle() != null ? va.getItemTitle().trim() : "");
            row.setProofImages(toJson(va.getProofImages()));
            row.setRemark(trimOrNull(va.getRemark()));
            row.setSortNo(va.getSortNo() != null ? va.getSortNo() : sortIdx);
            valueAddedMapper.insert(row);
            sortIdx++;
        }

        return buildHandbookDetailVO(handbookMapper.selectById(target.getId()), student, semCode);
    }

    @Transactional(rollbackFor = Exception.class)
    public HandbookDetailVO importFromDailyLog(String semesterCode, ImportLogToHandbookRequest req) {
        Long studentId = StpUtil.getLoginIdAsLong();
        SysUser student = userMapper.selectById(studentId);
        if (student == null || student.getClassId() == null) {
            throw new BusinessException("学生档案缺少有效行政班级信息");
        }

        PracDailyLog logEntity = dailyLogMapper.selectById(req.getLogId());
        if (logEntity == null) {
            throw new BusinessException(404, "所选平时实践记录不存在");
        }
        if (!Objects.equals(logEntity.getStudentId(), studentId)) {
            throw new ForbiddenException("仅允许导入本人创建的平时实践记录");
        }

        String section = normalizeUpper(req.getTargetSection());
        if (!"DAILY".equals(section) && !"SERVICE".equals(section) && !"PRO".equals(section)) {
            throw new BusinessException("targetSection 仅支持 DAILY / SERVICE / PRO");
        }

        String semCode = semesterCode.trim();
        EvalHandbook target = handbookMapper.selectOne(
                new LambdaQueryWrapper<EvalHandbook>()
                        .eq(EvalHandbook::getStudentId, studentId)
                        .eq(EvalHandbook::getSemesterCode, semCode)
        );
        if (target != null && !isEditableStatus(target.getSubmitStatus())) {
            throw new BusinessException("当前手册状态不允许修改或导入平时记录");
        }

        List<String> logImages = parseStringList(logEntity.getImageUrls());
        List<String> chosenImages;
        if (req.getSelectedImages() != null && !req.getSelectedImages().isEmpty()) {
            chosenImages = sanitizeImageUrls(req.getSelectedImages());
        } else {
            chosenImages = logImages;
        }
        if (chosenImages.size() > 5) {
            chosenImages = new ArrayList<>(chosenImages.subList(0, 5));
        }

        boolean isNew = (target == null);
        if (isNew) {
            target = new EvalHandbook();
            target.setStudentId(studentId);
            target.setClassId(student.getClassId());
            target.setSemesterCode(semCode);
            target.setSubmitStatus(0);
            target.setDailyImages("[]");
            target.setServiceImages("[]");
            target.setProImages("[]");
        }

        if ("DAILY".equals(section)) {
            target.setDailySourceLogId(logEntity.getId());
            target.setDailyTitle(logEntity.getTitle());
            target.setDailyEssay(logEntity.getContent());
            target.setDailyImages(toJson(chosenImages));
        } else if ("SERVICE".equals(section)) {
            target.setServiceSourceLogId(logEntity.getId());
            target.setServiceTitle(logEntity.getTitle());
            target.setServiceEssay(logEntity.getContent());
            target.setServiceImages(toJson(chosenImages));
        } else {
            target.setProSourceLogId(logEntity.getId());
            target.setProStoryTitle(logEntity.getTitle());
            target.setProStoryEssay(logEntity.getContent());
            List<ProImageAnchorDTO> anchors = new ArrayList<>();
            for (int i = 0; i < chosenImages.size(); i++) {
                anchors.add(new ProImageAnchorDTO(chosenImages.get(i), 0, ""));
            }
            target.setProImages(toJson(anchors));
        }

        if (isNew) {
            handbookMapper.insert(target);
        } else {
            handbookMapper.updateById(target);
        }
        return buildHandbookDetailVO(handbookMapper.selectById(target.getId()), student, semCode);
    }

    @Transactional(rollbackFor = Exception.class)
    public HandbookDetailVO submitHandbook(String semesterCode) {
        Long studentId = StpUtil.getLoginIdAsLong();
        SysUser student = userMapper.selectById(studentId);
        if (student == null || student.getClassId() == null) {
            throw new BusinessException("学生档案缺少有效行政班级信息");
        }
        String semCode = semesterCode.trim();
        EvalHandbook entity = handbookMapper.selectOne(
                new LambdaQueryWrapper<EvalHandbook>()
                        .eq(EvalHandbook::getStudentId, studentId)
                        .eq(EvalHandbook::getSemesterCode, semCode)
        );
        if (entity == null) {
            throw new BusinessException("请先填写并保存评价手册草稿后再正式提交");
        }
        if (!isEditableStatus(entity.getSubmitStatus())) {
            throw new BusinessException("当前手册状态为【" + statusLabelOf(entity.getSubmitStatus()) + "】，不可重复提交");
        }

        HandbookDetailVO detail = buildHandbookDetailVO(entity, student, semCode);
        List<HandbookViolationVO> violations = validateForOfficialSubmit(detail);
        if (!violations.isEmpty()) {
            throw new ValidationDetailsException(
                    "手册存在 " + violations.size() + " 项未达到山东政法学院规范要求，请按提示完善后再提交",
                    Map.of("violations", violations)
            );
        }

        entity.setSubmitStatus(1);
        entity.setReturnReason(null);
        entity.setSubmittedAt(LocalDateTime.now());
        handbookMapper.updateById(entity);
        return buildHandbookDetailVO(handbookMapper.selectById(entity.getId()), student, semCode);
    }

    @Transactional(rollbackFor = Exception.class)
    public HandbookDetailVO withdrawHandbook(String semesterCode) {
        Long studentId = StpUtil.getLoginIdAsLong();
        SysUser student = userMapper.selectById(studentId);
        String semCode = semesterCode.trim();
        EvalHandbook entity = handbookMapper.selectOne(
                new LambdaQueryWrapper<EvalHandbook>()
                        .eq(EvalHandbook::getStudentId, studentId)
                        .eq(EvalHandbook::getSemesterCode, semCode)
        );
        if (entity == null) {
            throw new BusinessException(404, "当前学期评价手册不存在");
        }
        if (!Objects.equals(entity.getSubmitStatus(), 1)) {
            throw new BusinessException("仅处于【待批阅】状态的手册允许撤回修改");
        }
        entity.setSubmitStatus(0);
        handbookMapper.updateById(entity);
        return buildHandbookDetailVO(handbookMapper.selectById(entity.getId()), student, semCode);
    }

    /**
     * 山政手册全量硬性提交校验引擎
     */
    public List<HandbookViolationVO> validateForOfficialSubmit(HandbookDetailVO vo) {
        List<HandbookViolationVO> list = new ArrayList<>();

        // 1. 防范例文字残留检测
        checkNoSampleText(vo.getTheoryEssay(), "理论学习心得", 0, "theoryEssay", list);
        checkNoSampleText(vo.getDailyTitle(), "日常劳动标题", 1, "dailyTitle", list);
        checkNoSampleText(vo.getDailyEssay(), "日常劳动文字阐述", 1, "dailyEssay", list);
        checkNoSampleText(vo.getServiceTitle(), "服务劳动标题", 1, "serviceTitle", list);
        checkNoSampleText(vo.getServiceEssay(), "服务劳动文字阐述", 1, "serviceEssay", list);
        checkNoSampleText(vo.getProStoryTitle(), "专业劳动自拟题目", 2, "proStoryTitle", list);
        checkNoSampleText(vo.getProStoryEssay(), "专业劳动实习故事", 2, "proStoryEssay", list);

        // 2. 模块一：理论学习评价（30分）
        if (vo.getTheoryFinished() == null || (vo.getTheoryFinished() != 0 && vo.getTheoryFinished() != 1)) {
            list.add(new HandbookViolationVO("理论学习评价", 0, "theoryFinished", "请选择“智慧树”劳动教育视频完成情况（已/未）"));
        }
        if (!StringUtils.hasText(vo.getTheoryScreenshotUrl())) {
            list.add(new HandbookViolationVO("理论学习评价", 0, "theoryScreenshotUrl", "请上传 1 张含个人信息的智慧树学习进度截图"));
        }
        if (vo.getTheoryWordCount() < 200) {
            list.add(new HandbookViolationVO("理论学习评价", 0, "theoryEssay",
                    "理论学习心得感悟纯文字不少于 200 字（当前 " + vo.getTheoryWordCount() + " 字，还差 " + (200 - vo.getTheoryWordCount()) + " 字）"));
        }

        // 3. 模块二（一）：日常劳动（10分）
        if (vo.getDailyWordCount() < 200) {
            list.add(new HandbookViolationVO("日常劳动", 1, "dailyEssay",
                    "日常劳动文字阐述纯文字不少于 200 字（当前 " + vo.getDailyWordCount() + " 字，还差 " + (200 - vo.getDailyWordCount()) + " 字）"));
        }
        int dailyImgCount = vo.getDailyImages() != null ? vo.getDailyImages().size() : 0;
        if (dailyImgCount < 1 || dailyImgCount > 5) {
            list.add(new HandbookViolationVO("日常劳动", 1, "dailyImages",
                    "日常劳动佐证照片强制要求 1~5 张（当前 " + dailyImgCount + " 张）"));
        }

        // 4. 模块二（二）：服务劳动（10分）
        if (vo.getServiceWordCount() < 200) {
            list.add(new HandbookViolationVO("服务劳动", 1, "serviceEssay",
                    "服务劳动文字阐述纯文字不少于 200 字（当前 " + vo.getServiceWordCount() + " 字，还差 " + (200 - vo.getServiceWordCount()) + " 字）"));
        }
        int serviceImgCount = vo.getServiceImages() != null ? vo.getServiceImages().size() : 0;
        if (serviceImgCount < 1 || serviceImgCount > 5) {
            list.add(new HandbookViolationVO("服务劳动", 1, "serviceImages",
                    "服务劳动佐证照片强制要求 1~5 张（当前 " + serviceImgCount + " 张）"));
        }

        // 5. 模块二（三）：专业劳动——我的实习故事（30分）
        if (!StringUtils.hasText(vo.getProStoryTitle())) {
            list.add(new HandbookViolationVO("专业劳动（实习故事）", 2, "proStoryTitle", "请填写专业劳动实习故事自拟题目"));
        }
        if (vo.getProWordCount() < 1500) {
            list.add(new HandbookViolationVO("专业劳动（实习故事）", 2, "proStoryEssay",
                    "我的实习故事正文纯文字不少于 1500 字（当前 " + vo.getProWordCount() + " 字，还差 " + (1500 - vo.getProWordCount()) + " 字）"));
        }
        int proImgCount = vo.getProImages() != null ? vo.getProImages().size() : 0;
        if (proImgCount < 1 || proImgCount > 5) {
            list.add(new HandbookViolationVO("专业劳动（实习故事）", 2, "proImages",
                    "专业劳动实习实拍照片强制要求 1~5 张（当前 " + proImgCount + " 张）"));
        }
        List<String> punctIssues = punctuationNormalizer.detectHalfWidthViolations(vo.getProStoryEssay());
        for (String pIssue : punctIssues) {
            list.add(new HandbookViolationVO("专业劳动（实习故事）", 2, "proStoryEssay", pIssue));
        }

        // 6. 模块三：个人增值评价（20分，上限10项）
        List<ValueAddedItemDTO> vaItems = vo.getValueAddedItems() != null ? vo.getValueAddedItems() : Collections.emptyList();
        if (vaItems.size() > 10) {
            list.add(new HandbookViolationVO("个人增值评价", 3, "valueAddedItems",
                    "个人增值评价三类总计上限为 10 项（当前 " + vaItems.size() + " 项）"));
        }
        for (int i = 0; i < vaItems.size(); i++) {
            ValueAddedItemDTO item = vaItems.get(i);
            checkNoSampleText(item.getItemTitle(), "个人增值第" + (i + 1) + "项", 3, "valueAddedItems", list);
            if (!StringUtils.hasText(item.getItemTitle())) {
                list.add(new HandbookViolationVO("个人增值评价", 3, "valueAddedItems",
                        "第 " + (i + 1) + " 条个人增值项目缺少文字描述"));
            }
            int pCount = item.getProofImages() != null ? item.getProofImages().size() : 0;
            if (pCount < 1 || pCount > 3) {
                list.add(new HandbookViolationVO("个人增值评价", 3, "valueAddedItems",
                        "个人增值项目【" + (StringUtils.hasText(item.getItemTitle()) ? item.getItemTitle() : ("#" + (i + 1))) + "】须附 1~3 张证明扫描件/截图"));
            }
        }

        return list;
    }

    // =========================================================================
    // 2. 跨角色鉴权详情查看 & 教师端班级手册进度台
    // =========================================================================

    public HandbookDetailVO getAuthorizedHandbookDetail(Long handbookId) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        EvalHandbook entity = handbookMapper.selectById(handbookId);
        if (entity == null) {
            throw new BusinessException(404, "目标评价手册不存在");
        }
        if (RoleType.STUDENT.name().equals(ctx.getRoleType())) {
            if (!Objects.equals(entity.getStudentId(), ctx.getUserId())) {
                throw new ForbiddenException("学生仅允许查看和导出本人的劳动修养评价手册");
            }
        } else if (RoleType.TEACHER.name().equals(ctx.getRoleType())) {
            classScopeHelper.assertCanAccessClass(ctx, entity.getClassId(), null);
        }
        SysUser student = userMapper.selectById(entity.getStudentId());
        if (student == null) {
            throw new BusinessException(404, "手册关联学生账号不存在");
        }
        return buildHandbookDetailVO(entity, student, entity.getSemesterCode());
    }

    @TeacherClassScope(classIdParam = "classId", semesterParam = "semesterCode")
    public TeacherHandbookListVO pageTeacherHandbooks(
            Long classId, String semesterCode, Integer submitStatus, String keyword, long page, long size) {
        List<SysClass> allowedClasses = classMapper.selectList(
                new LambdaQueryWrapper<SysClass>().orderByAsc(SysClass::getId)
        );
        Map<Long, String> classNameMap = allowedClasses.stream()
                .collect(Collectors.toMap(SysClass::getId, SysClass::getClassName));

        LambdaQueryWrapper<SysUser> stuWrapper = new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRoleType, RoleType.STUDENT.name());
        if (classId != null) {
            stuWrapper.eq(SysUser::getClassId, classId);
        }
        stuWrapper.orderByAsc(SysUser::getClassId).orderByAsc(SysUser::getUsername);

        List<SysUser> allClassStudents = userMapper.selectList(stuWrapper);
        List<EvalHandbook> semHandbooks = handbookMapper.selectList(
                new LambdaQueryWrapper<EvalHandbook>()
                        .eq(EvalHandbook::getSemesterCode, semesterCode)
        );
        Map<Long, EvalHandbook> handbookByStuId = semHandbooks.stream()
                .collect(Collectors.toMap(EvalHandbook::getStudentId, Function.identity(), (a, b) -> a));

        Set<Long> hbIds = semHandbooks.stream().map(EvalHandbook::getId).collect(Collectors.toSet());
        Map<Long, Long> vaCountMap = hbIds.isEmpty() ? Collections.emptyMap()
                : valueAddedMapper.selectList(
                        new LambdaQueryWrapper<EvalValueAdded>().in(EvalValueAdded::getHandbookId, hbIds)
                                .select(EvalValueAdded::getHandbookId)
                ).stream().collect(Collectors.groupingBy(EvalValueAdded::getHandbookId, Collectors.counting()));
        Map<Long, EvalGrade> gradeMap = hbIds.isEmpty() ? Collections.emptyMap()
                : gradeMapper.selectList(
                        new LambdaQueryWrapper<EvalGrade>().in(EvalGrade::getHandbookId, hbIds)
                ).stream().collect(Collectors.toMap(EvalGrade::getHandbookId, Function.identity(), (a, b) -> a));

        long cntTotal = allClassStudents.size();
        long cntNotStarted = 0, cntDraft = 0, cntPending = 0, cntReturned = 0, cntGraded = 0, cntFrozen = 0;

        List<TeacherHandbookListVO.StudentHandbookRow> rows = new ArrayList<>();
        String kw = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase(Locale.ROOT) : null;

        for (SysUser stu : allClassStudents) {
            EvalHandbook hb = handbookByStuId.get(stu.getId());
            int st = hb == null ? -1 : (hb.getSubmitStatus() == null ? 0 : hb.getSubmitStatus());
            switch (st) {
                case -1 -> cntNotStarted++;
                case 0 -> cntDraft++;
                case 1 -> cntPending++;
                case 2 -> cntReturned++;
                case 3 -> cntGraded++;
                case 4 -> cntFrozen++;
                default -> {}
            }

            if (submitStatus != null && submitStatus != st) {
                continue;
            }
            if (kw != null) {
                boolean match = (stu.getUsername() != null && stu.getUsername().toLowerCase(Locale.ROOT).contains(kw))
                        || (stu.getRealName() != null && stu.getRealName().toLowerCase(Locale.ROOT).contains(kw));
                if (!match) continue;
            }

            TeacherHandbookListVO.StudentHandbookRow r = new TeacherHandbookListVO.StudentHandbookRow();
            r.setStudentId(stu.getId());
            r.setUsername(stu.getUsername());
            r.setRealName(stu.getRealName());
            r.setClassId(stu.getClassId());
            r.setClassName(classNameMap.getOrDefault(stu.getClassId(), ""));
            r.setSubmitStatus(st);
            r.setSubmitStatusLabel(statusLabelOf(st));
            if (hb != null) {
                r.setHandbookId(hb.getId());
                r.setTheoryWordCount(PracticeLogService.countPureWords(hb.getTheoryEssay()));
                r.setDailyWordCount(PracticeLogService.countPureWords(hb.getDailyEssay()));
                r.setServiceWordCount(PracticeLogService.countPureWords(hb.getServiceEssay()));
                r.setProWordCount(PracticeLogService.countPureWords(hb.getProStoryEssay()));
                r.setValueAddedCount(vaCountMap.getOrDefault(hb.getId(), 0L).intValue());
                EvalGrade grade = gradeMap.get(hb.getId());
                if (grade != null) {
                    r.setScoreTotal(grade.getScoreTotal());
                }
                r.setSubmittedAt(hb.getSubmittedAt());
                r.setUpdatedAt(hb.getUpdatedAt());
            }
            rows.add(r);
        }

        int from = (int) Math.min((page - 1) * size, rows.size());
        int to = (int) Math.min(from + size, rows.size());

        Map<String, Long> summary = new LinkedHashMap<>();
        summary.put("total", cntTotal);
        summary.put("notStarted", cntNotStarted);
        summary.put("draft", cntDraft);
        summary.put("pendingReview", cntPending);
        summary.put("returned", cntReturned);
        summary.put("graded", cntGraded);
        summary.put("frozen", cntFrozen);

        TeacherHandbookListVO result = new TeacherHandbookListVO();
        result.setSemesterCode(semesterCode);
        result.setStatusSummary(summary);
        result.setStudents(new PageResponse<>(rows.size(), page, size, rows.subList(from, to)));
        return result;
    }

    // =========================================================================
    // 3. 聚合 VO 构造与辅助方法
    // =========================================================================

    public HandbookDetailVO buildHandbookDetailVO(EvalHandbook entity, SysUser student, String semCode) {
        HandbookDetailVO vo = new HandbookDetailVO();
        vo.setStudentId(student.getId());
        vo.setClassId(student.getClassId());
        vo.setUsername(student.getUsername());
        vo.setRealName(student.getRealName());
        vo.setSemesterCode(semCode);

        SysSemester sem = semesterMapper.selectOne(
                new LambdaQueryWrapper<SysSemester>().eq(SysSemester::getSemesterCode, semCode)
        );
        if (sem != null) {
            vo.setSemesterName(sem.getSemesterName());
            vo.setAcademicYear(sem.getAcademicYear());
        } else {
            vo.setSemesterName(semCode);
            vo.setAcademicYear(semCode.length() >= 9 ? semCode.substring(0, 9) : "2026-2027");
        }
        vo.setSemesterTermText(semCode.endsWith("-2") ? "二" : "一");

        if (student.getClassId() != null) {
            SysClass sc = classMapper.selectById(student.getClassId());
            if (sc != null) {
                vo.setClassName(sc.getClassName());
                vo.setMajorName(sc.getMajorName());
                vo.setClassLifecycleStatus(sc.getLifecycleStatus());
                SysDepartment dept = departmentMapper.selectById(sc.getDeptId());
                if (dept != null) {
                    vo.setDeptName(dept.getDeptName());
                }
            }
        }
        if (vo.getDeptName() == null && student.getDeptId() != null) {
            SysDepartment dept = departmentMapper.selectById(student.getDeptId());
            if (dept != null) vo.setDeptName(dept.getDeptName());
        }

        if (entity == null) {
            vo.setSubmitStatus(0);
            vo.setSubmitStatusLabel(statusLabelOf(0));
            vo.setDailyImages(Collections.emptyList());
            vo.setServiceImages(Collections.emptyList());
            vo.setProImages(Collections.emptyList());
            vo.setValueAddedItems(Collections.emptyList());
            vo.setValueAddedCounts(Map.of("HONOR", 0, "CERT", 0, "WORK", 0, "TOTAL", 0));
            return vo;
        }

        vo.setId(entity.getId());
        vo.setTheoryFinished(entity.getTheoryFinished());
        vo.setTheoryScreenshotUrl(entity.getTheoryScreenshotUrl());
        vo.setTheoryEssay(entity.getTheoryEssay());
        vo.setTheoryWordCount(PracticeLogService.countPureWords(entity.getTheoryEssay()));

        vo.setDailySourceLogId(entity.getDailySourceLogId());
        vo.setDailyTitle(entity.getDailyTitle());
        vo.setDailyEssay(entity.getDailyEssay());
        vo.setDailyWordCount(PracticeLogService.countPureWords(entity.getDailyEssay()));
        vo.setDailyImages(parseStringList(entity.getDailyImages()));

        vo.setServiceSourceLogId(entity.getServiceSourceLogId());
        vo.setServiceTitle(entity.getServiceTitle());
        vo.setServiceEssay(entity.getServiceEssay());
        vo.setServiceWordCount(PracticeLogService.countPureWords(entity.getServiceEssay()));
        vo.setServiceImages(parseStringList(entity.getServiceImages()));

        vo.setProSourceLogId(entity.getProSourceLogId());
        vo.setProStoryTitle(entity.getProStoryTitle());
        vo.setProStoryEssay(entity.getProStoryEssay());
        vo.setProWordCount(PracticeLogService.countPureWords(entity.getProStoryEssay()));
        vo.setProImages(parseProImages(entity.getProImages()));

        List<EvalValueAdded> rawVa = valueAddedMapper.selectList(
                new LambdaQueryWrapper<EvalValueAdded>()
                        .eq(EvalValueAdded::getHandbookId, entity.getId())
                        .orderByAsc(EvalValueAdded::getCategory)
                        .orderByAsc(EvalValueAdded::getSortNo)
                        .orderByAsc(EvalValueAdded::getId)
        );
        int honorCnt = 0, certCnt = 0, workCnt = 0;
        List<ValueAddedItemDTO> vaDtos = new ArrayList<>(rawVa.size());
        for (EvalValueAdded row : rawVa) {
            ValueAddedItemDTO dto = new ValueAddedItemDTO();
            dto.setId(row.getId());
            dto.setCategory(row.getCategory());
            dto.setItemTitle(row.getItemTitle());
            dto.setProofImages(parseStringList(row.getProofImages()));
            dto.setRemark(row.getRemark());
            dto.setSortNo(row.getSortNo());
            vaDtos.add(dto);
            if ("HONOR".equals(row.getCategory())) honorCnt++;
            else if ("CERT".equals(row.getCategory())) certCnt++;
            else if ("WORK".equals(row.getCategory())) workCnt++;
        }
        vo.setValueAddedItems(vaDtos);
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put("HONOR", honorCnt);
        counts.put("CERT", certCnt);
        counts.put("WORK", workCnt);
        counts.put("TOTAL", honorCnt + certCnt + workCnt);
        vo.setValueAddedCounts(counts);

        EvalGrade grade = gradeMapper.selectOne(
                new LambdaQueryWrapper<EvalGrade>().eq(EvalGrade::getHandbookId, entity.getId())
        );
        vo.setGrade(grade);

        vo.setSubmitStatus(entity.getSubmitStatus());
        vo.setSubmitStatusLabel(statusLabelOf(entity.getSubmitStatus()));
        vo.setReturnReason(entity.getReturnReason());
        vo.setContentHash(entity.getContentHash());
        vo.setExportedDocxUrl(entity.getExportedDocxUrl());
        vo.setDocxSha256(entity.getDocxSha256());
        vo.setSubmittedAt(entity.getSubmittedAt());
        vo.setUpdatedAt(entity.getUpdatedAt());
        return vo;
    }

    private void checkNoSampleText(
            String text, String section, int stepIdx, String field, List<HandbookViolationVO> list) {
        if (!StringUtils.hasText(text)) return;
        for (String marker : FORBIDDEN_SAMPLE_MARKERS) {
            if (text.contains(marker)) {
                list.add(new HandbookViolationVO(section, stepIdx, field,
                        "检测到残留示例提示文字【" + marker + "】，请清理后再提交"));
            }
        }
    }

    private boolean isEditableStatus(Integer st) {
        return st == null || st == 0 || st == 2;
    }

    public static String statusLabelOf(Integer status) {
        if (status == null) return "草稿";
        return switch (status) {
            case -1 -> "未开始";
            case 0 -> "草稿中";
            case 1 -> "待批阅";
            case 2 -> "退回修改";
            case 3 -> "已评分";
            case 4 -> "毕业封存";
            default -> "未知状态";
        };
    }

    private void assertNoVideoUrl(String url) {
        if (!StringUtils.hasText(url)) return;
        String lower = url.trim().toLowerCase(Locale.ROOT);
        int q = lower.indexOf('?');
        String path = q >= 0 ? lower.substring(0, q) : lower;
        for (String ext : FORBIDDEN_VIDEO_EXTS) {
            if (path.endsWith(ext)) {
                throw new BusinessException("平台严禁上传视频文件：" + ext);
            }
        }
    }

    private List<String> sanitizeImageUrls(List<String> urls) {
        if (urls == null || urls.isEmpty()) return Collections.emptyList();
        List<String> out = new ArrayList<>();
        for (String u : urls) {
            if (!StringUtils.hasText(u)) continue;
            assertNoVideoUrl(u);
            String cleaned = u.trim();
            if (!out.contains(cleaned)) out.add(cleaned);
        }
        return out;
    }

    private List<ProImageAnchorDTO> sanitizeProImages(List<ProImageAnchorDTO> raw) {
        if (raw == null || raw.isEmpty()) return Collections.emptyList();
        List<ProImageAnchorDTO> out = new ArrayList<>();
        for (ProImageAnchorDTO item : raw) {
            if (item == null || !StringUtils.hasText(item.getUrl())) continue;
            assertNoVideoUrl(item.getUrl());
            out.add(new ProImageAnchorDTO(
                    item.getUrl().trim(),
                    item.getAfterParagraph() != null ? item.getAfterParagraph() : 0,
                    item.getCaption() != null ? item.getCaption().trim() : ""
            ));
        }
        return out;
    }

    private String normalizeUpper(String s) {
        return s == null ? "" : s.trim().toUpperCase(Locale.ROOT);
    }

    private String trimOrNull(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }

    private List<String> parseStringList(String json) {
        if (!StringUtils.hasText(json)) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private List<ProImageAnchorDTO> parseProImages(String json) {
        if (!StringUtils.hasText(json)) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<ProImageAnchorDTO>>() {});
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
