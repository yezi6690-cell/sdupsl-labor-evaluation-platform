package cn.edu.sdupsl.labor.service;

import cn.dev33.satoken.stp.StpUtil;
import cn.edu.sdupsl.labor.common.enums.RoleType;
import cn.edu.sdupsl.labor.common.exception.BusinessException;
import cn.edu.sdupsl.labor.dto.handbook.ProImageAnchorDTO;
import cn.edu.sdupsl.labor.dto.log.StageUpdateItemDTO;
import cn.edu.sdupsl.labor.entity.ActInternalEvent;
import cn.edu.sdupsl.labor.entity.ActInternalSignup;
import cn.edu.sdupsl.labor.entity.DiscPost;
import cn.edu.sdupsl.labor.entity.DiscReply;
import cn.edu.sdupsl.labor.entity.DiscTopic;
import cn.edu.sdupsl.labor.entity.EduResource;
import cn.edu.sdupsl.labor.entity.EduResourceProgress;
import cn.edu.sdupsl.labor.entity.EvalGrade;
import cn.edu.sdupsl.labor.entity.EvalHandbook;
import cn.edu.sdupsl.labor.entity.EvalValueAdded;
import cn.edu.sdupsl.labor.entity.PracDailyLog;
import cn.edu.sdupsl.labor.entity.RepAnnualSummary;
import cn.edu.sdupsl.labor.entity.SysClass;
import cn.edu.sdupsl.labor.entity.SysDepartment;
import cn.edu.sdupsl.labor.entity.SysUser;
import cn.edu.sdupsl.labor.mapper.ActInternalEventMapper;
import cn.edu.sdupsl.labor.mapper.ActInternalSignupMapper;
import cn.edu.sdupsl.labor.mapper.DiscPostMapper;
import cn.edu.sdupsl.labor.mapper.DiscReplyMapper;
import cn.edu.sdupsl.labor.mapper.DiscTopicMapper;
import cn.edu.sdupsl.labor.mapper.EduResourceMapper;
import cn.edu.sdupsl.labor.mapper.EduResourceProgressMapper;
import cn.edu.sdupsl.labor.mapper.EvalGradeMapper;
import cn.edu.sdupsl.labor.mapper.EvalHandbookMapper;
import cn.edu.sdupsl.labor.mapper.EvalValueAddedMapper;
import cn.edu.sdupsl.labor.mapper.PracDailyLogMapper;
import cn.edu.sdupsl.labor.mapper.RepAnnualSummaryMapper;
import cn.edu.sdupsl.labor.mapper.SysClassMapper;
import cn.edu.sdupsl.labor.mapper.SysDepartmentMapper;
import cn.edu.sdupsl.labor.mapper.SysUserMapper;
import cn.edu.sdupsl.labor.vo.report.AnnualReportVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 第四阶段（M4）学生专属年度劳动成长总结报告多维实时聚合与快照持久化服务（类 Steam Replay 深度画像版）。
 * 注意：不挂载 @CheckClassActive，确保毕业3年封存期内校友仍可随时查阅与生成历史学年报告。
 */
@Service
public class AnnualReportService {

    private static final Set<String> FORBIDDEN_VIDEO_EXTS = Set.of(
            ".mp4", ".mov", ".avi", ".mkv", ".webm", ".flv", ".wmv", ".m4v", ".3gp"
    );
    private static final int[] ACADEMIC_MONTH_ORDER = {9, 10, 11, 12, 1, 2, 3, 4, 5, 6, 7, 8};
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final RepAnnualSummaryMapper summaryMapper;
    private final SysUserMapper userMapper;
    private final SysClassMapper classMapper;
    private final SysDepartmentMapper departmentMapper;
    private final ActInternalEventMapper eventMapper;
    private final ActInternalSignupMapper signupMapper;
    private final PracDailyLogMapper dailyLogMapper;
    private final EvalHandbookMapper handbookMapper;
    private final EvalValueAddedMapper valueAddedMapper;
    private final EvalGradeMapper gradeMapper;
    private final EduResourceMapper resourceMapper;
    private final EduResourceProgressMapper resourceProgressMapper;
    private final DiscTopicMapper topicMapper;
    private final DiscPostMapper postMapper;
    private final DiscReplyMapper replyMapper;
    private final ObjectMapper objectMapper;

    public AnnualReportService(
            RepAnnualSummaryMapper summaryMapper,
            SysUserMapper userMapper,
            SysClassMapper classMapper,
            SysDepartmentMapper departmentMapper,
            ActInternalEventMapper eventMapper,
            ActInternalSignupMapper signupMapper,
            PracDailyLogMapper dailyLogMapper,
            EvalHandbookMapper handbookMapper,
            EvalValueAddedMapper valueAddedMapper,
            EvalGradeMapper gradeMapper,
            EduResourceMapper resourceMapper,
            EduResourceProgressMapper resourceProgressMapper,
            DiscTopicMapper topicMapper,
            DiscPostMapper postMapper,
            DiscReplyMapper replyMapper,
            ObjectMapper objectMapper) {
        this.summaryMapper = summaryMapper;
        this.userMapper = userMapper;
        this.classMapper = classMapper;
        this.departmentMapper = departmentMapper;
        this.eventMapper = eventMapper;
        this.signupMapper = signupMapper;
        this.dailyLogMapper = dailyLogMapper;
        this.handbookMapper = handbookMapper;
        this.valueAddedMapper = valueAddedMapper;
        this.gradeMapper = gradeMapper;
        this.resourceMapper = resourceMapper;
        this.resourceProgressMapper = resourceProgressMapper;
        this.topicMapper = topicMapper;
        this.postMapper = postMapper;
        this.replyMapper = replyMapper;
        this.objectMapper = objectMapper;
    }

    public AnnualReportVO getAnnualReport(String academicYear) {
        Long studentId = StpUtil.getLoginIdAsLong();
        String year = normalizeYear(academicYear);
        RepAnnualSummary existing = summaryMapper.selectOne(
                new LambdaQueryWrapper<RepAnnualSummary>()
                        .eq(RepAnnualSummary::getStudentId, studentId)
                        .eq(RepAnnualSummary::getYearLabel, year)
        );
        if (existing != null) {
            AnnualReportVO vo = buildVO(existing, userMapper.selectById(studentId));
            // 兼容旧版快照：若快照尚未包含深度分析字段则自动无感刷新一次
            if (vo.getMetrics() != null && vo.getMetrics().containsKey("achievements")) {
                return vo;
            }
        }
        return generateAnnualReport(year);
    }

    @Transactional(rollbackFor = Exception.class)
    public AnnualReportVO generateAnnualReport(String academicYear) {
        Long studentId = StpUtil.getLoginIdAsLong();
        String year = normalizeYear(academicYear);
        String semPrefix = year + "-";

        SysUser student = userMapper.selectById(studentId);
        if (student == null || student.getClassId() == null) {
            throw new BusinessException("学生账号缺少有效班级信息");
        }
        SysClass sc = classMapper.selectById(student.getClassId());

        // 月度脉冲桶初始化（按学年 9月 ~ 次年8月）
        Map<Integer, int[]> monthBuckets = new LinkedHashMap<>();
        for (int m : ACADEMIC_MONTH_ORDER) {
            // [0]=actions, [1]=words, [2]=photos
            monthBuckets.put(m, new int[]{0, 0, 0});
        }
        List<MilestoneSeed> milestoneSeeds = new ArrayList<>();

        // 1. 入学天数
        int enrollYear = (sc != null && sc.getEnrollYear() != null) ? sc.getEnrollYear() : 2024;
        LocalDate enrollDate = LocalDate.of(enrollYear, 9, 1);
        long enrolledDays = Math.max(1L, ChronoUnit.DAYS.between(enrollDate, LocalDate.now()));

        // 2. 指定学年的校内活动有效报名及参与明细
        List<ActInternalEvent> yearEvents = eventMapper.selectList(
                new LambdaQueryWrapper<ActInternalEvent>()
                        .likeRight(ActInternalEvent::getSemesterCode, semPrefix)
        );
        Map<Long, ActInternalEvent> eventById = yearEvents.stream()
                .collect(Collectors.toMap(ActInternalEvent::getId, Function.identity(), (a, b) -> a));

        List<ActInternalSignup> mySignups = eventById.isEmpty() ? Collections.emptyList()
                : signupMapper.selectList(
                        new LambdaQueryWrapper<ActInternalSignup>()
                                .eq(ActInternalSignup::getStudentId, studentId)
                                .eq(ActInternalSignup::getSignupStatus, 1)
                                .in(ActInternalSignup::getEventId, eventById.keySet())
                                .orderByAsc(ActInternalSignup::getCreatedAt)
                );
        int eventSignupCount = mySignups.size();
        List<Map<String, Object>> joinedEvents = new ArrayList<>();
        Set<String> coveredLaborTypes = new LinkedHashSet<>();

        for (ActInternalSignup su : mySignups) {
            ActInternalEvent ev = eventById.get(su.getEventId());
            if (ev == null) continue;
            if (StringUtils.hasText(ev.getLaborType())) {
                coveredLaborTypes.add(ev.getLaborType());
            }
            LocalDateTime anchorTime = su.getCreatedAt() != null ? su.getCreatedAt() : ev.getEventStartTime();
            if (anchorTime != null) {
                addMonthMetric(monthBuckets, anchorTime.getMonthValue(), 1, 0, 0);
                milestoneSeeds.add(new MilestoneSeed(
                        anchorTime.toLocalDate(),
                        "EVENT",
                        "校内实践报名",
                        ev.getTitle(),
                        "集合地点：" + (ev.getLocation() != null ? ev.getLocation() : "校内")
                ));
            }
            Map<String, Object> je = new LinkedHashMap<>();
            je.put("eventId", ev.getId());
            je.put("title", ev.getTitle());
            je.put("laborType", ev.getLaborType());
            je.put("laborTypeLabel", laborTypeLabel(ev.getLaborType()));
            je.put("location", ev.getLocation());
            je.put("eventDate", ev.getEventStartTime() != null ? ev.getEventStartTime().toLocalDate().format(DATE_FMT) : "");
            joinedEvents.add(je);
        }

        // 3. 指定学年的平时图文实践记录
        List<PracDailyLog> yearLogs = dailyLogMapper.selectList(
                new LambdaQueryWrapper<PracDailyLog>()
                        .eq(PracDailyLog::getStudentId, studentId)
                        .and(w -> w.eq(PracDailyLog::getAcademicYear, year)
                                .or()
                                .likeRight(PracDailyLog::getSemesterCode, semPrefix))
                        .orderByDesc(PracDailyLog::getOccurDate)
        );
        int dailyLogCount = yearLogs.size();
        int dailyTypeCnt = 0, serviceTypeCnt = 0, proTypeCnt = 0;
        int logWordTotal = 0;
        int stageUpdateTotal = 0;
        Set<String> allPhotoUrls = new LinkedHashSet<>();

        String longestPieceTitle = "";
        int longestPieceWords = 0;

        for (PracDailyLog l : yearLogs) {
            if ("DAILY".equals(l.getLaborType())) dailyTypeCnt++;
            else if ("SERVICE".equals(l.getLaborType())) serviceTypeCnt++;
            else if ("PRO".equals(l.getLaborType())) proTypeCnt++;
            if (StringUtils.hasText(l.getLaborType())) {
                coveredLaborTypes.add(l.getLaborType());
            }

            int wc = l.getWordCount() != null ? l.getWordCount() : PracticeLogService.countPureWords(l.getContent());
            logWordTotal += wc;
            if (wc > longestPieceWords) {
                longestPieceWords = wc;
                longestPieceTitle = l.getTitle();
            }

            List<String> imgs = parseStringList(l.getImageUrls());
            for (String u : imgs) {
                if (StringUtils.hasText(u)) allPhotoUrls.add(u.trim());
            }
            List<StageUpdateItemDTO> stages = parseStages(l.getStageUpdates());
            stageUpdateTotal += stages.size();

            LocalDate d = l.getOccurDate() != null ? l.getOccurDate()
                    : (l.getCreatedAt() != null ? l.getCreatedAt().toLocalDate() : LocalDate.now());
            addMonthMetric(monthBuckets, d.getMonthValue(), 1 + stages.size(), wc, imgs.size());
            milestoneSeeds.add(new MilestoneSeed(
                    d,
                    "LOG",
                    laborTypeLabel(l.getLaborType()) + "记录",
                    l.getTitle(),
                    "撰写 " + wc + " 字" + (imgs.isEmpty() ? "" : " · 定格 " + imgs.size() + " 张实拍图")
            ));
        }

        // 4. 指定学年的评价手册、个人增值成果与评分记录
        List<EvalHandbook> yearHandbooks = handbookMapper.selectList(
                new LambdaQueryWrapper<EvalHandbook>()
                        .eq(EvalHandbook::getStudentId, studentId)
                        .likeRight(EvalHandbook::getSemesterCode, semPrefix)
                        .orderByDesc(EvalHandbook::getSemesterCode)
        );
        int handbookWordTotal = 0;
        int theoryWords = 0, dailyWords = 0, serviceWords = 0, proWords = 0;
        Map<String, Object> signatureStory = null;

        for (EvalHandbook hb : yearHandbooks) {
            int tw = PracticeLogService.countPureWords(hb.getTheoryEssay());
            int dw = PracticeLogService.countPureWords(hb.getDailyEssay());
            int sw = PracticeLogService.countPureWords(hb.getServiceEssay());
            int pw = PracticeLogService.countPureWords(hb.getProStoryEssay());
            theoryWords = Math.max(theoryWords, tw);
            dailyWords = Math.max(dailyWords, dw);
            serviceWords = Math.max(serviceWords, sw);
            proWords = Math.max(proWords, pw);
            handbookWordTotal += tw + dw + sw + pw;

            if (dw >= 50) coveredLaborTypes.add("DAILY");
            if (sw >= 50) coveredLaborTypes.add("SERVICE");
            if (pw >= 100) coveredLaborTypes.add("PRO");

            if (pw > longestPieceWords) {
                longestPieceWords = pw;
                longestPieceTitle = StringUtils.hasText(hb.getProStoryTitle()) ? hb.getProStoryTitle() : "我的专业劳动实习故事";
            }

            List<String> dImgs = parseStringList(hb.getDailyImages());
            List<String> sImgs = parseStringList(hb.getServiceImages());
            List<ProImageAnchorDTO> pImgs = parseProImages(hb.getProImages());
            int hbPhotoCnt = 0;
            for (String u : dImgs) {
                if (StringUtils.hasText(u)) { allPhotoUrls.add(u.trim()); hbPhotoCnt++; }
            }
            for (String u : sImgs) {
                if (StringUtils.hasText(u)) { allPhotoUrls.add(u.trim()); hbPhotoCnt++; }
            }
            for (ProImageAnchorDTO pi : pImgs) {
                if (pi != null && StringUtils.hasText(pi.getUrl())) { allPhotoUrls.add(pi.getUrl().trim()); hbPhotoCnt++; }
            }
            if (StringUtils.hasText(hb.getTheoryScreenshotUrl())) {
                allPhotoUrls.add(hb.getTheoryScreenshotUrl().trim());
                hbPhotoCnt++;
            }

            if (signatureStory == null && pw > 0) {
                signatureStory = new LinkedHashMap<>();
                signatureStory.put("title", StringUtils.hasText(hb.getProStoryTitle()) ? hb.getProStoryTitle() : "我的专业劳动实习故事");
                signatureStory.put("wordCount", pw);
                signatureStory.put("photoCount", pImgs.size());
                signatureStory.put("categoryLabel", "专业劳动 · 代表作");
                signatureStory.put("excerpt", truncate(hb.getProStoryEssay(), 165));
            }

            LocalDateTime hbAnchor = hb.getSubmittedAt() != null ? hb.getSubmittedAt()
                    : (hb.getUpdatedAt() != null ? hb.getUpdatedAt() : hb.getCreatedAt());
            int hbMonth = hbAnchor != null ? hbAnchor.getMonthValue() : 10;
            addMonthMetric(monthBuckets, hbMonth, 1, tw + dw + sw + pw, hbPhotoCnt);

            if (hb.getSubmittedAt() != null) {
                milestoneSeeds.add(new MilestoneSeed(
                        hb.getSubmittedAt().toLocalDate(),
                        "HANDBOOK",
                        "评价手册提交",
                        "正式提交《劳动修养评价手册》（" + hb.getSemesterCode() + "）",
                        "合集纯文字 " + (tw + dw + sw + pw) + " 字"
                ));
            }
        }

        if (signatureStory == null && !yearLogs.isEmpty()) {
            PracDailyLog topLog = yearLogs.stream()
                    .max(Comparator.comparingInt(l -> l.getWordCount() != null ? l.getWordCount() : 0))
                    .orElse(yearLogs.get(0));
            signatureStory = new LinkedHashMap<>();
            signatureStory.put("title", topLog.getTitle());
            signatureStory.put("wordCount", topLog.getWordCount() != null ? topLog.getWordCount() : PracticeLogService.countPureWords(topLog.getContent()));
            signatureStory.put("photoCount", parseStringList(topLog.getImageUrls()).size());
            signatureStory.put("categoryLabel", laborTypeLabel(topLog.getLaborType()) + " · 精选纪实");
            signatureStory.put("excerpt", truncate(topLog.getContent(), 165));
        }

        List<Long> hbIds = yearHandbooks.stream().map(EvalHandbook::getId).toList();
        List<EvalValueAdded> vaRows = hbIds.isEmpty() ? Collections.emptyList()
                : valueAddedMapper.selectList(
                        new LambdaQueryWrapper<EvalValueAdded>()
                                .in(EvalValueAdded::getHandbookId, hbIds)
                                .orderByAsc(EvalValueAdded::getCategory)
                                .orderByAsc(EvalValueAdded::getSortNo)
                );
        List<Map<String, Object>> vaBadges = new ArrayList<>();
        int honorVaCnt = 0, certVaCnt = 0, workVaCnt = 0;
        for (EvalValueAdded va : vaRows) {
            if ("HONOR".equals(va.getCategory())) honorVaCnt++;
            else if ("CERT".equals(va.getCategory())) certVaCnt++;
            else if ("WORK".equals(va.getCategory())) workVaCnt++;

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("category", va.getCategory());
            item.put("categoryLabel", vaCategoryLabel(va.getCategory()));
            item.put("itemTitle", va.getItemTitle());
            item.put("remark", va.getRemark());
            item.put("proofImages", parseStringList(va.getProofImages()));
            vaBadges.add(item);
        }

        List<EvalGrade> yearGrades = hbIds.isEmpty() ? Collections.emptyList()
                : gradeMapper.selectList(
                        new LambdaQueryWrapper<EvalGrade>()
                                .in(EvalGrade::getHandbookId, hbIds)
                                .orderByDesc(EvalGrade::getGradedAt)
                );
        for (EvalGrade g : yearGrades) {
            if (g.getGradedAt() != null) {
                milestoneSeeds.add(new MilestoneSeed(
                        g.getGradedAt().toLocalDate(),
                        "GRADE",
                        "教师评定出炉",
                        "课程总评获评 " + g.getScoreTotal() + " 分",
                        truncate(g.getOverallComment(), 48)
                ));
            }
        }

        // 5. 课程资源已学数量与打卡时间
        List<EduResource> yearRes = resourceMapper.selectList(
                new LambdaQueryWrapper<EduResource>()
                        .likeRight(EduResource::getSemesterCode, semPrefix)
        );
        Map<Long, String> resTitleMap = yearRes.stream()
                .collect(Collectors.toMap(EduResource::getId, EduResource::getTitle, (a, b) -> a));
        List<EduResourceProgress> myResProgs = resTitleMap.isEmpty() ? Collections.emptyList()
                : resourceProgressMapper.selectList(
                        new LambdaQueryWrapper<EduResourceProgress>()
                                .eq(EduResourceProgress::getStudentId, studentId)
                                .in(EduResourceProgress::getResourceId, resTitleMap.keySet())
                                .orderByAsc(EduResourceProgress::getFirstLearnedAt)
                );
        int learnedResourceCount = myResProgs.size();
        int totalResourceViews = 0;
        for (EduResourceProgress rp : myResProgs) {
            int vt = rp.getViewTimes() != null ? rp.getViewTimes() : 1;
            totalResourceViews += vt;
            if (rp.getFirstLearnedAt() != null) {
                addMonthMetric(monthBuckets, rp.getFirstLearnedAt().getMonthValue(), 1, 0, 0);
            }
        }
        if (!myResProgs.isEmpty() && myResProgs.get(0).getFirstLearnedAt() != null) {
            EduResourceProgress firstRp = myResProgs.get(0);
            milestoneSeeds.add(new MilestoneSeed(
                    firstRp.getFirstLearnedAt().toLocalDate(),
                    "RESOURCE",
                    "课程导学打卡",
                    resTitleMap.getOrDefault(firstRp.getResourceId(), "实践课程资源学习"),
                    "全年累计学习课程资源 " + learnedResourceCount + " 份（共参看 " + totalResourceViews + " 次）"
            ));
        }

        // 6. 讨论组发帖、评论互动、获赞、精华帖与教师红章点评
        List<DiscTopic> yearTopics = topicMapper.selectList(
                new LambdaQueryWrapper<DiscTopic>()
                        .likeRight(DiscTopic::getSemesterCode, semPrefix)
                        .select(DiscTopic::getId, DiscTopic::getTitle)
        );
        Map<Long, String> topicTitleMap = yearTopics.stream()
                .collect(Collectors.toMap(DiscTopic::getId, DiscTopic::getTitle, (a, b) -> a));

        List<DiscPost> yearPosts = topicTitleMap.isEmpty() ? Collections.emptyList()
                : postMapper.selectList(
                        new LambdaQueryWrapper<DiscPost>()
                                .eq(DiscPost::getStudentId, studentId)
                                .in(DiscPost::getTopicId, topicTitleMap.keySet())
                                .orderByDesc(DiscPost::getIsFeatured)
                                .orderByDesc(DiscPost::getLikeCount)
                                .orderByDesc(DiscPost::getCreatedAt)
                );

        int replySentCount = 0;
        if (!topicTitleMap.isEmpty()) {
            Long rCnt = replyMapper.selectCount(
                    new LambdaQueryWrapper<DiscReply>()
                            .eq(DiscReply::getUserId, studentId)
                            .in(DiscReply::getTopicId, topicTitleMap.keySet())
            );
            replySentCount = rCnt != null ? rCnt.intValue() : 0;
        }

        int discussionPostCount = yearPosts.size();
        int discussionLikeTotal = 0;
        int featuredPostCount = 0;
        int teacherStampedPostCount = 0;
        int postWordTotal = 0;
        List<Map<String, Object>> featuredHighlights = new ArrayList<>();
        String fallbackTeacherComment = null;

        for (DiscPost p : yearPosts) {
            discussionLikeTotal += p.getLikeCount() != null ? p.getLikeCount() : 0;
            int pWords = PracticeLogService.countPureWords(p.getContent());
            postWordTotal += pWords;
            List<String> pImgs = parseStringList(p.getImageUrls());
            for (String u : pImgs) {
                if (StringUtils.hasText(u)) allPhotoUrls.add(u.trim());
            }
            if (p.getCreatedAt() != null) {
                addMonthMetric(monthBuckets, p.getCreatedAt().getMonthValue(), 1, pWords, pImgs.size());
            }
            if (Integer.valueOf(1).equals(p.getIsFeatured())) {
                featuredPostCount++;
            }
            if (StringUtils.hasText(p.getTeacherComment())) {
                teacherStampedPostCount++;
                if (fallbackTeacherComment == null) {
                    fallbackTeacherComment = p.getTeacherComment().trim();
                }
            }
            if (Integer.valueOf(1).equals(p.getIsFeatured()) || StringUtils.hasText(p.getTeacherComment())) {
                LocalDate pDate = p.getTeacherCommentAt() != null ? p.getTeacherCommentAt().toLocalDate()
                        : (p.getCreatedAt() != null ? p.getCreatedAt().toLocalDate() : LocalDate.now());
                milestoneSeeds.add(new MilestoneSeed(
                        pDate,
                        "DISCUSSION",
                        "讨论组高光",
                        topicTitleMap.getOrDefault(p.getTopicId(), "心得交流话题"),
                        Integer.valueOf(1).equals(p.getIsFeatured()) ? "获评教师精选帖子" : "获任课教师红章点评"
                ));
            }
            if (featuredHighlights.size() < 3
                    && (Integer.valueOf(1).equals(p.getIsFeatured()) || StringUtils.hasText(p.getTeacherComment()) || featuredHighlights.isEmpty())) {
                Map<String, Object> hl = new LinkedHashMap<>();
                hl.put("topicTitle", topicTitleMap.getOrDefault(p.getTopicId(), "心得讨论"));
                hl.put("excerpt", truncate(p.getContent(), 110));
                hl.put("likeCount", p.getLikeCount() != null ? p.getLikeCount() : 0);
                hl.put("replyCount", p.getReplyCount() != null ? p.getReplyCount() : 0);
                hl.put("isFeatured", Integer.valueOf(1).equals(p.getIsFeatured()));
                hl.put("teacherComment", p.getTeacherComment());
                featuredHighlights.add(hl);
            }
        }

        // 7. 合成五维能力雷达与实际分值
        String scoreSource;
        double scoreTheory, scoreDaily, scoreService, scorePro, scoreValueAdded, scoreTotal;
        int pctTheory, pctDaily, pctService, pctPro, pctValueAdded;

        if (!yearGrades.isEmpty()) {
            scoreSource = "GRADED";
            scoreTheory = avgDecimal(yearGrades, EvalGrade::getScoreTheory);
            scoreDaily = avgDecimal(yearGrades, EvalGrade::getScoreDaily);
            scoreService = avgDecimal(yearGrades, EvalGrade::getScoreService);
            scorePro = avgDecimal(yearGrades, EvalGrade::getScorePro);
            scoreValueAdded = avgDecimal(yearGrades, EvalGrade::getScoreValueAdded);
            scoreTotal = avgDecimal(yearGrades, EvalGrade::getScoreTotal);

            pctTheory = toPercent(scoreTheory, 30.0);
            pctDaily = toPercent(scoreDaily, 10.0);
            pctService = toPercent(scoreService, 10.0);
            pctPro = toPercent(scorePro, 30.0);
            pctValueAdded = toPercent(scoreValueAdded, 20.0);
        } else {
            scoreSource = "ESTIMATED";
            pctTheory = Math.min(100, (int) Math.round(theoryWords * 100.0 / 200.0));
            pctDaily = Math.min(100, (int) Math.round(Math.max(dailyWords, dailyTypeCnt * 120) * 100.0 / 200.0));
            pctService = Math.min(100, (int) Math.round(Math.max(serviceWords, serviceTypeCnt * 120) * 100.0 / 200.0));
            pctPro = Math.min(100, (int) Math.round(Math.max(proWords, proTypeCnt * 600) * 100.0 / 1500.0));
            pctValueAdded = Math.min(100, vaBadges.size() * 20);

            scoreTheory = round1(pctTheory * 30.0 / 100.0);
            scoreDaily = round1(pctDaily * 10.0 / 100.0);
            scoreService = round1(pctService * 10.0 / 100.0);
            scorePro = round1(pctPro * 30.0 / 100.0);
            scoreValueAdded = round1(pctValueAdded * 20.0 / 100.0);
            scoreTotal = round1(scoreTheory + scoreDaily + scoreService + scorePro + scoreValueAdded);
        }

        // 8. 班级横向对标（计算本班五维均值与本人班级超越百分比）
        ClassCohortStats cohort = computeClassCohortBenchmark(
                student.getClassId(), studentId, semPrefix, year, scoreTotal,
                handbookWordTotal + logWordTotal + postWordTotal);

        List<Map<String, Object>> radarDimensions = List.of(
                radarEntry("理论修养", pctTheory, cohort.avgPctTheory(), scoreTheory, 30.0),
                radarEntry("日常劳动", pctDaily, cohort.avgPctDaily(), scoreDaily, 10.0),
                radarEntry("服务担当", pctService, cohort.avgPctService(), scoreService, 10.0),
                radarEntry("专业实务", pctPro, cohort.avgPctPro(), scorePro, 30.0),
                radarEntry("个人增值", pctValueAdded, cohort.avgPctValueAdded(), scoreValueAdded, 20.0)
        );

        // 9. 最强优势维度、综合段位评级 & 年度荣誉称号标签
        Map<String, Object> bestDim = radarDimensions.stream()
                .max(Comparator.comparingInt(m -> ((Number) m.get("percent")).intValue()))
                .orElse(radarDimensions.get(0));
        String topDimName = String.valueOf(bestDim.get("name"));

        String rankTier;
        String rankTitle;
        if (scoreTotal >= 90.0) {
            rankTier = "S+";
            rankTitle = "卓越典范 · 崇法笃行";
        } else if (scoreTotal >= 80.0) {
            rankTier = "S";
            rankTitle = "先锋标兵 · 知行合一";
        } else if (scoreTotal >= 68.0) {
            rankTier = "A";
            rankTitle = "勤勉学子 · 稳步精进";
        } else {
            rankTier = "B";
            rankTitle = "成长新锐 · 蓄力前行";
        }

        List<String> honorTags = buildHonorTags(
                topDimName, eventSignupCount, dailyLogCount, featuredPostCount, vaBadges.size(), scoreTotal);

        // 10. 摘录任课教师真实评语
        String teacherQuote = null;
        for (EvalGrade g : yearGrades) {
            if (StringUtils.hasText(g.getOverallComment())) {
                teacherQuote = g.getOverallComment().trim();
                break;
            }
        }
        if (teacherQuote == null) {
            teacherQuote = fallbackTeacherComment;
        }
        if (teacherQuote == null) {
            teacherQuote = "崇法尚德、知行合一，愿你在每一次脚踏实地的劳动实践中持续沉淀山政学子的担当与光彩！";
        }

        int totalWords = handbookWordTotal + logWordTotal + postWordTotal;
        int totalPhotos = allPhotoUrls.size();
        List<String> highlightPhotos = allPhotoUrls.stream().limit(8).toList();
        int readingMinutes = Math.max(1, (int) Math.round(totalWords / 360.0));

        // 11. 组装 12 个月度脉冲序列 & 峰值月份
        String[] yearParts = year.contains("-") ? year.split("-") : new String[]{"2026", "2027"};
        String startYr = yearParts[0];
        String endYr = yearParts.length > 1 ? yearParts[1] : startYr;
        List<Map<String, Object>> monthlyTimeline = new ArrayList<>(12);
        int activeMonthsCount = 0;
        String peakMonth = "10月";
        int peakMonthWords = 0;
        int peakMonthActions = 0;

        for (int m : ACADEMIC_MONTH_ORDER) {
            int[] arr = monthBuckets.get(m);
            String yrPrefix = (m >= 9 ? startYr : endYr);
            String label = m + "月";
            Map<String, Object> pt = new LinkedHashMap<>();
            pt.put("month", label);
            pt.put("fullMonth", yrPrefix + "-" + String.format("%02d", m));
            pt.put("actionCount", arr[0]);
            pt.put("wordCount", arr[1]);
            pt.put("photoCount", arr[2]);
            monthlyTimeline.add(pt);
            if (arr[0] > 0 || arr[1] > 0) {
                activeMonthsCount++;
            }
            if (arr[1] > peakMonthWords || (arr[1] == peakMonthWords && arr[0] > peakMonthActions)) {
                peakMonth = label;
                peakMonthWords = arr[1];
                peakMonthActions = arr[0];
            }
        }

        // 12. 类 Steam 稀有度成就勋章柜（结合全校真实学生比例动态计算解锁率）
        List<Map<String, Object>> achievements = buildSteamAchievements(
                proWords, scoreTotal, scoreSource, coveredLaborTypes.size(),
                totalWords, vaBadges.size(), featuredPostCount + teacherStampedPostCount,
                eventSignupCount, learnedResourceCount);
        long unlockedAchCnt = achievements.stream()
                .filter(a -> Boolean.TRUE.equals(a.get("unlocked")))
                .count();

        // 13. 年度时间轴关键节点（按日期升序取代表性 8 条）
        milestoneSeeds.sort(Comparator.comparing(MilestoneSeed::date));
        List<Map<String, Object>> timelineMilestones = milestoneSeeds.stream()
                .limit(8)
                .map(ms -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("date", ms.date().format(DATE_FMT));
                    item.put("type", ms.type());
                    item.put("tag", ms.tag());
                    item.put("title", ms.title());
                    item.put("detail", ms.detail());
                    return item;
                }).toList();

        // 14. 字数构成拆解
        Map<String, Integer> wordBreakdown = new LinkedHashMap<>();
        wordBreakdown.put("theory", theoryWords);
        wordBreakdown.put("daily", dailyWords);
        wordBreakdown.put("service", serviceWords);
        wordBreakdown.put("pro", proWords);
        wordBreakdown.put("dailyLogs", logWordTotal);
        wordBreakdown.put("discussions", postWordTotal);

        String summaryText = String.format(
                "%s 学年，你在山东政法学院累计活跃 %d 个月份，报名参与 %d 场校内实践活动、记录 %d 篇平时实践动态、完成 %d 份课程资源学习，"
                        + "执笔写下 %d 字真挚感悟并用镜头定格 %d 帧劳动现场；综合表现位列本班前 %d%%，在【%s】维度尤为耀眼，"
                        + "解锁年度成就 %d/%d 项，荣获“%s”年度称号。",
                year, Math.max(1, activeMonthsCount), eventSignupCount, dailyLogCount, learnedResourceCount,
                totalWords, totalPhotos, Math.max(1, 100 - cohort.classPercentile() + 1),
                topDimName, unlockedAchCnt, achievements.size(), honorTags.get(0)
        );

        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("yearLabel", year);
        metrics.put("enrolledDays", enrolledDays);
        metrics.put("rankTier", rankTier);
        metrics.put("rankTitle", rankTitle);
        metrics.put("classPercentile", cohort.classPercentile());
        metrics.put("classStudentTotal", cohort.classStudentTotal());
        metrics.put("classAvgScore", cohort.classAvgScore());
        metrics.put("eventSignupCount", eventSignupCount);
        metrics.put("joinedEvents", joinedEvents);
        metrics.put("dailyLogCount", dailyLogCount);
        metrics.put("stageUpdateTotal", stageUpdateTotal);
        metrics.put("coveredLaborTypeCount", coveredLaborTypes.size());
        metrics.put("dailyLogDistribution", Map.of("DAILY", dailyTypeCnt, "SERVICE", serviceTypeCnt, "PRO", proTypeCnt));
        metrics.put("totalWordCount", totalWords);
        metrics.put("readingMinutesEstimate", readingMinutes);
        metrics.put("longestPieceTitle", longestPieceTitle);
        metrics.put("longestPieceWords", longestPieceWords);
        metrics.put("wordBreakdown", wordBreakdown);
        metrics.put("signatureStory", signatureStory);
        metrics.put("totalPhotoCount", totalPhotos);
        metrics.put("learnedResourceCount", learnedResourceCount);
        metrics.put("totalResourceViews", totalResourceViews);
        metrics.put("scoreSource", scoreSource);
        metrics.put("scoreTheory", scoreTheory);
        metrics.put("scoreDaily", scoreDaily);
        metrics.put("scoreService", scoreService);
        metrics.put("scorePro", scorePro);
        metrics.put("scoreValueAdded", scoreValueAdded);
        metrics.put("scoreTotal", scoreTotal);
        metrics.put("radarDimensions", radarDimensions);
        metrics.put("topDimension", topDimName);
        metrics.put("honorTags", honorTags);
        metrics.put("valueAddedCount", vaBadges.size());
        metrics.put("valueAddedBreakdown", Map.of("HONOR", honorVaCnt, "CERT", certVaCnt, "WORK", workVaCnt));
        metrics.put("valueAddedItems", vaBadges);
        metrics.put("highlightPhotos", highlightPhotos);
        metrics.put("discussionPostCount", discussionPostCount);
        metrics.put("replySentCount", replySentCount);
        metrics.put("discussionLikeTotal", discussionLikeTotal);
        metrics.put("featuredPostCount", featuredPostCount);
        metrics.put("featuredHighlights", featuredHighlights);
        metrics.put("monthlyTimeline", monthlyTimeline);
        metrics.put("activeMonthsCount", activeMonthsCount);
        metrics.put("peakMonth", peakMonth);
        metrics.put("peakMonthWords", peakMonthWords);
        metrics.put("peakMonthActions", peakMonthActions);
        metrics.put("achievements", achievements);
        metrics.put("unlockedAchievementCount", unlockedAchCnt);
        metrics.put("totalAchievementCount", achievements.size());
        metrics.put("timelineMilestones", timelineMilestones);

        String metricsJson = toJson(metrics);
        LocalDateTime now = LocalDateTime.now();

        RepAnnualSummary existing = summaryMapper.selectOne(
                new LambdaQueryWrapper<RepAnnualSummary>()
                        .eq(RepAnnualSummary::getStudentId, studentId)
                        .eq(RepAnnualSummary::getYearLabel, year)
        );
        if (existing == null) {
            RepAnnualSummary entity = new RepAnnualSummary();
            entity.setStudentId(studentId);
            entity.setClassId(student.getClassId());
            entity.setYearLabel(year);
            entity.setMetricsJson(metricsJson);
            entity.setTeacherQuote(teacherQuote);
            entity.setSummaryText(summaryText);
            entity.setGeneratedAt(now);
            summaryMapper.insert(entity);
            return buildVO(summaryMapper.selectById(entity.getId()), student);
        } else {
            existing.setClassId(student.getClassId());
            existing.setMetricsJson(metricsJson);
            existing.setTeacherQuote(teacherQuote);
            existing.setSummaryText(summaryText);
            existing.setGeneratedAt(now);
            summaryMapper.updateById(existing);
            return buildVO(summaryMapper.selectById(existing.getId()), student);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public AnnualReportVO savePosterUrl(String academicYear, String posterImgUrl) {
        if (!StringUtils.hasText(posterImgUrl)) {
            throw new BusinessException("海报图片 URL 不能为空");
        }
        String cleaned = posterImgUrl.trim();
        String lower = cleaned.toLowerCase(Locale.ROOT);
        int q = lower.indexOf('?');
        String path = q >= 0 ? lower.substring(0, q) : lower;
        for (String vExt : FORBIDDEN_VIDEO_EXTS) {
            if (path.endsWith(vExt)) {
                throw new BusinessException("海报仅支持图片格式，禁止视频链接：" + vExt);
            }
        }

        Long studentId = StpUtil.getLoginIdAsLong();
        String year = normalizeYear(academicYear);
        RepAnnualSummary existing = summaryMapper.selectOne(
                new LambdaQueryWrapper<RepAnnualSummary>()
                        .eq(RepAnnualSummary::getStudentId, studentId)
                        .eq(RepAnnualSummary::getYearLabel, year)
        );
        if (existing == null) {
            generateAnnualReport(year);
            existing = summaryMapper.selectOne(
                    new LambdaQueryWrapper<RepAnnualSummary>()
                            .eq(RepAnnualSummary::getStudentId, studentId)
                            .eq(RepAnnualSummary::getYearLabel, year)
            );
        }
        existing.setPosterImgUrl(cleaned);
        summaryMapper.updateById(existing);
        return buildVO(summaryMapper.selectById(existing.getId()), userMapper.selectById(studentId));
    }

    // =========================================================================
    // 班级横向基准对标与成就解锁率核算
    // =========================================================================

    private record MilestoneSeed(LocalDate date, String type, String tag, String title, String detail) {}

    private record ClassCohortStats(
            int classStudentTotal,
            int classPercentile,
            double classAvgScore,
            int avgPctTheory,
            int avgPctDaily,
            int avgPctService,
            int avgPctPro,
            int avgPctValueAdded) {}

    private ClassCohortStats computeClassCohortBenchmark(
            Long classId, Long currentStuId, String semPrefix, String year, double myScore, int myTotalWords) {
        List<SysUser> classmates = userMapper.selectList(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getRoleType, RoleType.STUDENT.name())
                        .eq(SysUser::getClassId, classId)
        );
        int totalStudents = Math.max(1, classmates.size());
        List<Long> stuIds = classmates.stream().map(SysUser::getId).toList();

        List<EvalHandbook> classHbs = stuIds.isEmpty() ? Collections.emptyList()
                : handbookMapper.selectList(
                        new LambdaQueryWrapper<EvalHandbook>()
                                .in(EvalHandbook::getStudentId, stuIds)
                                .likeRight(EvalHandbook::getSemesterCode, semPrefix)
                );
        Map<Long, EvalHandbook> hbByStu = new HashMap<>();
        for (EvalHandbook hb : classHbs) {
            hbByStu.putIfAbsent(hb.getStudentId(), hb);
        }

        List<Long> hbIds = classHbs.stream().map(EvalHandbook::getId).toList();
        Map<Long, EvalGrade> gradeByHb = hbIds.isEmpty() ? Collections.emptyMap()
                : gradeMapper.selectList(new LambdaQueryWrapper<EvalGrade>().in(EvalGrade::getHandbookId, hbIds))
                .stream().collect(Collectors.toMap(EvalGrade::getHandbookId, Function.identity(), (a, b) -> a));
        Map<Long, Long> vaCntByHb = hbIds.isEmpty() ? Collections.emptyMap()
                : valueAddedMapper.selectList(new LambdaQueryWrapper<EvalValueAdded>().in(EvalValueAdded::getHandbookId, hbIds))
                .stream().collect(Collectors.groupingBy(EvalValueAdded::getHandbookId, Collectors.counting()));

        Map<Long, Integer> logWordsByStu = stuIds.isEmpty() ? Collections.emptyMap()
                : dailyLogMapper.selectList(
                        new LambdaQueryWrapper<PracDailyLog>()
                                .in(PracDailyLog::getStudentId, stuIds)
                                .and(w -> w.eq(PracDailyLog::getAcademicYear, year).or().likeRight(PracDailyLog::getSemesterCode, semPrefix))
                ).stream().collect(Collectors.groupingBy(
                        PracDailyLog::getStudentId,
                        Collectors.summingInt(l -> l.getWordCount() != null ? l.getWordCount() : 0)
                ));

        double sumScore = 0;
        int sumTh = 0, sumDa = 0, sumSv = 0, sumPr = 0, sumVa = 0;
        int lowerOrEqualPeers = 0;
        double myComposite = myScore * 100.0 + Math.min(99.0, myTotalWords / 100.0);

        for (SysUser peer : classmates) {
            EvalHandbook hb = hbByStu.get(peer.getId());
            EvalGrade gr = hb != null ? gradeByHb.get(hb.getId()) : null;
            int pTh, pDa, pSv, pPr, pVa;
            double pScore;
            int peerWords = logWordsByStu.getOrDefault(peer.getId(), 0);

            if (gr != null) {
                pScore = gr.getScoreTotal() != null ? gr.getScoreTotal().doubleValue() : 0;
                pTh = toPercent(gr.getScoreTheory() != null ? gr.getScoreTheory().doubleValue() : 0, 30.0);
                pDa = toPercent(gr.getScoreDaily() != null ? gr.getScoreDaily().doubleValue() : 0, 10.0);
                pSv = toPercent(gr.getScoreService() != null ? gr.getScoreService().doubleValue() : 0, 10.0);
                pPr = toPercent(gr.getScorePro() != null ? gr.getScorePro().doubleValue() : 0, 30.0);
                pVa = toPercent(gr.getScoreValueAdded() != null ? gr.getScoreValueAdded().doubleValue() : 0, 20.0);
            } else if (hb != null) {
                int tw = PracticeLogService.countPureWords(hb.getTheoryEssay());
                int dw = PracticeLogService.countPureWords(hb.getDailyEssay());
                int sw = PracticeLogService.countPureWords(hb.getServiceEssay());
                int pw = PracticeLogService.countPureWords(hb.getProStoryEssay());
                peerWords += tw + dw + sw + pw;
                pTh = Math.min(100, (int) Math.round(tw * 100.0 / 200.0));
                pDa = Math.min(100, (int) Math.round(dw * 100.0 / 200.0));
                pSv = Math.min(100, (int) Math.round(sw * 100.0 / 200.0));
                pPr = Math.min(100, (int) Math.round(pw * 100.0 / 1500.0));
                pVa = Math.min(100, vaCntByHb.getOrDefault(hb.getId(), 0L).intValue() * 20);
                pScore = round1(pTh * 0.3 + pDa * 0.1 + pSv * 0.1 + pPr * 0.3 + pVa * 0.2);
            } else {
                pTh = 45;
                pDa = peerWords > 0 ? 55 : 40;
                pSv = peerWords > 0 ? 55 : 40;
                pPr = 40;
                pVa = 30;
                pScore = round1(pTh * 0.3 + pDa * 0.1 + pSv * 0.1 + pPr * 0.3 + pVa * 0.2);
            }

            sumScore += pScore;
            sumTh += pTh;
            sumDa += pDa;
            sumSv += pSv;
            sumPr += pPr;
            sumVa += pVa;

            if (!Objects.equals(peer.getId(), currentStuId)) {
                double peerComposite = pScore * 100.0 + Math.min(99.0, peerWords / 100.0);
                if (myComposite >= peerComposite) {
                    lowerOrEqualPeers++;
                }
            }
        }

        int percentile = totalStudents <= 1 ? 99
                : Math.min(99, Math.max(15, (int) Math.round(lowerOrEqualPeers * 100.0 / (totalStudents - 1))));
        return new ClassCohortStats(
                totalStudents,
                percentile,
                round1(sumScore / totalStudents),
                Math.max(35, sumTh / totalStudents),
                Math.max(35, sumDa / totalStudents),
                Math.max(35, sumSv / totalStudents),
                Math.max(35, sumPr / totalStudents),
                Math.max(25, sumVa / totalStudents)
        );
    }

    private List<Map<String, Object>> buildSteamAchievements(
            int proWords, double scoreTotal, String scoreSource, int coveredTypes,
            int totalWords, int vaCount, int featuredOrStamped, int eventCount, int resCount) {

        long schoolStudents = Math.max(1L, userMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getRoleType, RoleType.STUDENT.name())
        ));
        long graded90Cnt = gradeMapper.selectCount(
                new LambdaQueryWrapper<EvalGrade>().ge(EvalGrade::getScoreTotal, new BigDecimal("90.0"))
        );
        long submittedHbCnt = handbookMapper.selectCount(
                new LambdaQueryWrapper<EvalHandbook>().ge(EvalHandbook::getSubmitStatus, 1)
        );
        long featuredStuCnt = postMapper.selectList(
                new LambdaQueryWrapper<DiscPost>().eq(DiscPost::getIsFeatured, 1).select(DiscPost::getStudentId)
        ).stream().map(DiscPost::getStudentId).distinct().count();
        long learnedStuCnt = resourceProgressMapper.selectList(
                new LambdaQueryWrapper<EduResourceProgress>().select(EduResourceProgress::getStudentId)
        ).stream().map(EduResourceProgress::getStudentId).distinct().count();

        List<Map<String, Object>> list = new ArrayList<>();
        list.add(achievementEntry("MASTER_STORY", "卷宗匠心",
                "独立完成纯文字不少于 1500 字的专业劳动《我的实习故事》",
                "LEGENDARY", proWords >= 1500, Math.min(proWords, 1500) + " / 1500 字",
                calcGlobalRate(submittedHbCnt, schoolStudents, 18)));
        list.add(achievementEntry("HONOR_90", "山政劳动楷模",
                "学期《劳动修养评价手册》获任课教师评定 90 分及以上",
                "LEGENDARY", "GRADED".equals(scoreSource) && scoreTotal >= 90.0,
                round1(scoreTotal) + " / 90.0 分",
                calcGlobalRate(graded90Cnt, schoolStudents, 12)));
        list.add(achievementEntry("TRIPLE_CROWN", "三维全满贯",
                "学年内完整践行日常劳动、服务劳动与专业劳动三大板块",
                "EPIC", coveredTypes >= 3, coveredTypes + " / 3 类劳动",
                calcGlobalRate(submittedHbCnt, schoolStudents, 24)));
        list.add(achievementEntry("PEN_2500", "千言笃行",
                "学年累计撰写理论感悟、实践记录与讨论心得突破 2500 字",
                "EPIC", totalWords >= 2500, Math.min(totalWords, 2500) + " / 2500 字",
                calcGlobalRate(submittedHbCnt, schoolStudents, 22)));
        list.add(achievementEntry("VALUE_ADDED_3", "多元勋章家",
                "在荣誉奖项、资格证书、作品论文中累计获认 3 项及以上成果",
                "EPIC", vaCount >= 3, Math.min(vaCount, 3) + " / 3 项成果",
                calcGlobalRate(submittedHbCnt, schoolStudents, 20)));
        list.add(achievementEntry("COMMUNITY_STAR", "思辨发声者",
                "在活动心得讨论组获评精华帖或任课教师专属红章点评",
                "RARE", featuredOrStamped >= 1, (featuredOrStamped >= 1 ? "已获加精/师评" : "待获加精"),
                calcGlobalRate(featuredStuCnt, schoolStudents, 19)));
        list.add(achievementEntry("EVENT_PIONEER", "躬行先锋",
                "学年内主动报名参与 2 场及以上校内劳动实践活动",
                "RARE", eventCount >= 2, Math.min(eventCount, 2) + " / 2 场活动",
                34));
        list.add(achievementEntry("SCHOLAR_CHECKIN", "知行导学",
                "完成实践教学课程视频或导学课件学习打卡",
                "RARE", resCount >= 1, (resCount >= 1 ? "已学 " + resCount + " 份" : "0 / 1 份"),
                calcGlobalRate(learnedStuCnt, schoolStudents, 42)));
        return list;
    }

    private int calcGlobalRate(long unlockedUsers, long totalStudents, int floorFallback) {
        if (totalStudents <= 0 || unlockedUsers <= 0) return floorFallback;
        return (int) Math.min(96, Math.max(8, Math.round(unlockedUsers * 100.0 / totalStudents)));
    }

    private Map<String, Object> achievementEntry(
            String code, String title, String desc, String rarity,
            boolean unlocked, String progressText, int globalUnlockRate) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", code);
        m.put("title", title);
        m.put("desc", desc);
        m.put("rarity", rarity);
        m.put("unlocked", unlocked);
        m.put("progressText", progressText);
        m.put("globalUnlockRate", globalUnlockRate);
        return m;
    }

    private void addMonthMetric(Map<Integer, int[]> buckets, int monthVal, int actions, int words, int photos) {
        int[] b = buckets.get(monthVal);
        if (b != null) {
            b[0] += actions;
            b[1] += words;
            b[2] += photos;
        }
    }

    // =========================================================================
    // 辅助计算方法
    // =========================================================================

    private AnnualReportVO buildVO(RepAnnualSummary entity, SysUser student) {
        AnnualReportVO vo = new AnnualReportVO();
        vo.setId(entity.getId());
        vo.setStudentId(entity.getStudentId());
        vo.setYearLabel(entity.getYearLabel());
        vo.setTeacherQuote(entity.getTeacherQuote());
        vo.setSummaryText(entity.getSummaryText());
        vo.setPosterImgUrl(entity.getPosterImgUrl());
        vo.setGeneratedAt(entity.getGeneratedAt());

        if (student != null) {
            vo.setUsername(student.getUsername());
            vo.setRealName(student.getRealName());
            if (student.getClassId() != null) {
                SysClass sc = classMapper.selectById(student.getClassId());
                if (sc != null) {
                    vo.setClassName(sc.getClassName());
                    vo.setClassLifecycleStatus(sc.getLifecycleStatus());
                    SysDepartment dept = departmentMapper.selectById(sc.getDeptId());
                    if (dept != null) vo.setDeptName(dept.getDeptName());
                }
            }
        }
        try {
            Map<String, Object> parsed = objectMapper.readValue(
                    entity.getMetricsJson(), new TypeReference<Map<String, Object>>() {});
            vo.setMetrics(parsed);
        } catch (Exception e) {
            vo.setMetrics(Collections.emptyMap());
        }
        return vo;
    }

    private List<String> buildHonorTags(
            String topDimName, int eventCount, int logCount, int featuredCount, int vaCount, double scoreTotal) {
        Set<String> tags = new LinkedHashSet<>();
        switch (topDimName) {
            case "专业实务" -> tags.add("法治实践先锋");
            case "服务担当" -> tags.add("社区公益之星");
            case "理论修养" -> tags.add("尚德明理标兵");
            case "日常劳动" -> tags.add("校园笃行模范");
            case "个人增值" -> tags.add("多元成长菁英");
            default -> tags.add("劳动修养先锋");
        }
        if (featuredCount >= 1) {
            tags.add("讨论组精华达人");
        }
        if (eventCount >= 2) {
            tags.add("实践活动积极分子");
        }
        if (logCount >= 2) {
            tags.add("勤勉记录达人");
        }
        if (vaCount >= 3) {
            tags.add("荣誉增值满格星");
        }
        if (scoreTotal >= 90.0) {
            tags.add("山政劳动楷模");
        }
        if (tags.size() < 2) {
            tags.add("知行合一笃行者");
        }
        return tags.stream().limit(4).toList();
    }

    private Map<String, Object> radarEntry(String name, int percent, int classAvgPercent, double score, double maxScore) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("percent", percent);
        m.put("classAvgPercent", classAvgPercent);
        m.put("score", score);
        m.put("maxScore", maxScore);
        return m;
    }

    private double avgDecimal(List<EvalGrade> grades, Function<EvalGrade, BigDecimal> getter) {
        BigDecimal sum = BigDecimal.ZERO;
        int count = 0;
        for (EvalGrade g : grades) {
            BigDecimal v = getter.apply(g);
            if (v != null) {
                sum = sum.add(v);
                count++;
            }
        }
        if (count == 0) return 0.0;
        return sum.divide(BigDecimal.valueOf(count), 1, RoundingMode.HALF_UP).doubleValue();
    }

    private int toPercent(double val, double max) {
        if (max <= 0) return 0;
        return Math.max(0, Math.min(100, (int) Math.round(val * 100.0 / max)));
    }

    private double round1(double val) {
        return Math.round(val * 10.0) / 10.0;
    }

    private String normalizeYear(String academicYear) {
        if (!StringUtils.hasText(academicYear)) {
            throw new BusinessException("学年参数不能为空，例如 2026-2027");
        }
        String y = academicYear.trim();
        if (y.length() > 16) {
            throw new BusinessException("学年编码格式不合法");
        }
        return y;
    }

    private String vaCategoryLabel(String cat) {
        if (cat == null) return "其他";
        return switch (cat) {
            case "HONOR" -> "荣誉奖项";
            case "CERT" -> "资格证书";
            case "WORK" -> "作品论文";
            default -> cat;
        };
    }

    private String laborTypeLabel(String type) {
        if (type == null) return "综合实践";
        return switch (type) {
            case "DAILY" -> "日常劳动";
            case "SERVICE" -> "服务劳动";
            case "PRO" -> "专业劳动";
            default -> "综合实践";
        };
    }

    private String truncate(String s, int maxLen) {
        if (s == null) return "";
        String t = s.trim().replaceAll("\\s+", " ");
        return t.length() <= maxLen ? t : t.substring(0, maxLen) + "...";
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

    private List<StageUpdateItemDTO> parseStages(String json) {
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
            throw new BusinessException("年度报告快照序列化失败: " + e.getMessage());
        }
    }
}
