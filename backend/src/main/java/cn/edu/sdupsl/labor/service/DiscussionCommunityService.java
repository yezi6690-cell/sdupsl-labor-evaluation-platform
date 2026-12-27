package cn.edu.sdupsl.labor.service;

import cn.edu.sdupsl.labor.common.api.PageResponse;
import cn.edu.sdupsl.labor.common.enums.LaborType;
import cn.edu.sdupsl.labor.common.enums.RoleType;
import cn.edu.sdupsl.labor.common.exception.BusinessException;
import cn.edu.sdupsl.labor.common.exception.ForbiddenException;
import cn.edu.sdupsl.labor.dto.discussion.PostCreateRequest;
import cn.edu.sdupsl.labor.dto.discussion.PostModerateRequest;
import cn.edu.sdupsl.labor.dto.discussion.ReplyCreateRequest;
import cn.edu.sdupsl.labor.dto.discussion.TopicSaveRequest;
import cn.edu.sdupsl.labor.entity.ActInternalEvent;
import cn.edu.sdupsl.labor.entity.DiscLike;
import cn.edu.sdupsl.labor.entity.DiscPost;
import cn.edu.sdupsl.labor.entity.DiscReply;
import cn.edu.sdupsl.labor.entity.DiscTopic;
import cn.edu.sdupsl.labor.entity.PracDailyLog;
import cn.edu.sdupsl.labor.entity.SysClass;
import cn.edu.sdupsl.labor.entity.SysSemester;
import cn.edu.sdupsl.labor.entity.SysUser;
import cn.edu.sdupsl.labor.mapper.ActInternalEventMapper;
import cn.edu.sdupsl.labor.mapper.DiscLikeMapper;
import cn.edu.sdupsl.labor.mapper.DiscPostMapper;
import cn.edu.sdupsl.labor.mapper.DiscReplyMapper;
import cn.edu.sdupsl.labor.mapper.DiscTopicMapper;
import cn.edu.sdupsl.labor.mapper.PracDailyLogMapper;
import cn.edu.sdupsl.labor.mapper.SysClassMapper;
import cn.edu.sdupsl.labor.mapper.SysSemesterMapper;
import cn.edu.sdupsl.labor.mapper.SysUserMapper;
import cn.edu.sdupsl.labor.security.ClassScopeHelper;
import cn.edu.sdupsl.labor.security.context.UserSessionContext;
import cn.edu.sdupsl.labor.vo.discussion.DiscPostVO;
import cn.edu.sdupsl.labor.vo.discussion.DiscTopicVO;
import cn.edu.sdupsl.labor.vo.discussion.TopicParticipationVO;
import cn.edu.sdupsl.labor.vo.log.PracticeLogVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DiscussionCommunityService {

    private static final Set<String> FORBIDDEN_VIDEO_EXTS = Set.of(
            ".mp4", ".mov", ".avi", ".mkv", ".webm", ".flv", ".wmv", ".m4v", ".3gp"
    );

    private final DiscTopicMapper topicMapper;
    private final DiscPostMapper postMapper;
    private final DiscReplyMapper replyMapper;
    private final DiscLikeMapper likeMapper;
    private final PracDailyLogMapper dailyLogMapper;
    private final ActInternalEventMapper eventMapper;
    private final SysClassMapper classMapper;
    private final SysUserMapper userMapper;
    private final SysSemesterMapper semesterMapper;
    private final ClassScopeHelper classScopeHelper;
    private final AdminOrgService adminOrgService;
    private final ObjectMapper objectMapper;

    public DiscussionCommunityService(
            DiscTopicMapper topicMapper,
            DiscPostMapper postMapper,
            DiscReplyMapper replyMapper,
            DiscLikeMapper likeMapper,
            PracDailyLogMapper dailyLogMapper,
            ActInternalEventMapper eventMapper,
            SysClassMapper classMapper,
            SysUserMapper userMapper,
            SysSemesterMapper semesterMapper,
            ClassScopeHelper classScopeHelper,
            AdminOrgService adminOrgService,
            ObjectMapper objectMapper) {
        this.topicMapper = topicMapper;
        this.postMapper = postMapper;
        this.replyMapper = replyMapper;
        this.likeMapper = likeMapper;
        this.dailyLogMapper = dailyLogMapper;
        this.eventMapper = eventMapper;
        this.classMapper = classMapper;
        this.userMapper = userMapper;
        this.semesterMapper = semesterMapper;
        this.classScopeHelper = classScopeHelper;
        this.adminOrgService = adminOrgService;
        this.objectMapper = objectMapper;
    }

    // =========================================================================
    // 1. 话题管理与可见性分页查询
    // =========================================================================

    public PageResponse<DiscTopicVO> pageVisibleTopics(
            String semesterCode, Long linkedEventId, String keyword, long page, long size) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        String sem = StringUtils.hasText(semesterCode) ? semesterCode.trim() : null;

        LambdaQueryWrapper<DiscTopic> wrapper = new LambdaQueryWrapper<DiscTopic>()
                .orderByAsc(DiscTopic::getStatus)
                .orderByDesc(DiscTopic::getCreatedAt)
                .orderByDesc(DiscTopic::getId);
        if (sem != null) {
            wrapper.eq(DiscTopic::getSemesterCode, sem);
        }
        if (linkedEventId != null) {
            wrapper.eq(DiscTopic::getLinkedEventId, linkedEventId);
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(DiscTopic::getTitle, kw).or().like(DiscTopic::getPromptContent, kw));
        }

        List<DiscTopic> all = topicMapper.selectList(wrapper);
        List<DiscTopic> visible = new ArrayList<>();
        for (DiscTopic t : all) {
            if (canViewTopic(ctx, t)) {
                visible.add(t);
            }
        }

        int safePage = (int) Math.max(1, page);
        int safeSize = (int) Math.max(1, Math.min(size, 100));
        int from = Math.min((safePage - 1) * safeSize, visible.size());
        int to = Math.min(from + safeSize, visible.size());
        List<DiscTopic> slice = visible.subList(from, to);

        List<DiscTopicVO> vos = assembleTopicVOs(ctx, slice);
        return new PageResponse<>(visible.size(), safePage, safeSize, vos);
    }

    @Transactional(rollbackFor = Exception.class)
    public DiscTopicVO createTopic(TopicSaveRequest req) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        String sem = StringUtils.hasText(req.getSemesterCode())
                ? req.getSemesterCode().trim() : adminOrgService.getCurrentSemesterCode();
        List<Long> targetClassIds = validateAndSanitizeTargetClasses(ctx, req.getTargetClassIds(), sem);
        String laborType = normalizeLaborType(req.getLaborType());

        DiscTopic topic = new DiscTopic();
        topic.setTeacherId(ctx.getUserId());
        topic.setSemesterCode(sem);
        topic.setLinkedEventId(req.getLinkedEventId());
        topic.setLaborType(laborType);
        topic.setTitle(req.getTitle().trim());
        topic.setPromptContent(req.getPromptContent().trim());
        topic.setTargetClassIds(toJson(targetClassIds));
        topic.setDeadline(req.getDeadline());
        topic.setPostCount(0);
        topic.setStatus(Integer.valueOf(2).equals(req.getStatus()) ? 2 : 1);

        topicMapper.insert(topic);
        return assembleTopicVOs(ctx, List.of(topicMapper.selectById(topic.getId()))).get(0);
    }

    @Transactional(rollbackFor = Exception.class)
    public DiscTopicVO updateTopic(Long id, TopicSaveRequest req) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        DiscTopic existing = topicMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "讨论话题不存在");
        }
        assertCanManageTopic(ctx, existing);

        String sem = StringUtils.hasText(req.getSemesterCode()) ? req.getSemesterCode().trim() : existing.getSemesterCode();
        List<Long> targetClassIds = validateAndSanitizeTargetClasses(ctx, req.getTargetClassIds(), sem);

        existing.setSemesterCode(sem);
        existing.setLinkedEventId(req.getLinkedEventId());
        existing.setLaborType(normalizeLaborType(req.getLaborType()));
        existing.setTitle(req.getTitle().trim());
        existing.setPromptContent(req.getPromptContent().trim());
        existing.setTargetClassIds(toJson(targetClassIds));
        existing.setDeadline(req.getDeadline());
        if (req.getStatus() != null) {
            existing.setStatus(req.getStatus() == 2 ? 2 : 1);
        }

        topicMapper.updateById(existing);
        return assembleTopicVOs(ctx, List.of(topicMapper.selectById(id))).get(0);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteTopic(Long id) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        DiscTopic existing = topicMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "讨论话题不存在");
        }
        assertCanManageTopic(ctx, existing);

        List<DiscPost> posts = postMapper.selectList(
                new LambdaQueryWrapper<DiscPost>().eq(DiscPost::getTopicId, id).select(DiscPost::getId)
        );
        List<Long> postIds = posts.stream().map(DiscPost::getId).toList();
        if (!postIds.isEmpty()) {
            likeMapper.delete(new LambdaQueryWrapper<DiscLike>().in(DiscLike::getPostId, postIds));
            replyMapper.delete(new LambdaQueryWrapper<DiscReply>().in(DiscReply::getPostId, postIds));
            postMapper.delete(new LambdaQueryWrapper<DiscPost>().eq(DiscPost::getTopicId, id));
        }
        topicMapper.deleteById(id);
    }

    public TopicParticipationVO getTopicParticipation(Long topicId) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        DiscTopic topic = topicMapper.selectById(topicId);
        if (topic == null) {
            throw new BusinessException(404, "讨论话题不存在");
        }
        assertCanViewTopic(ctx, topic);

        List<Long> targetClassIds = parseLongList(topic.getTargetClassIds());
        List<Long> scopedClassIds;
        if (RoleType.ADMIN.name().equals(ctx.getRoleType())) {
            scopedClassIds = targetClassIds;
        } else {
            List<Long> allowed = classScopeHelper.getTeacherAllowedClassIds(ctx, topic.getSemesterCode());
            scopedClassIds = targetClassIds.stream().filter(allowed::contains).toList();
        }

        TopicParticipationVO vo = new TopicParticipationVO();
        vo.setTopicId(topic.getId());
        vo.setTopicTitle(topic.getTitle());

        if (scopedClassIds.isEmpty()) {
            vo.setClassStats(Collections.emptyList());
            vo.setUnpostedStudentList(Collections.emptyList());
            return vo;
        }

        Map<Long, String> classNameMap = classMapper.selectBatchIds(scopedClassIds).stream()
                .collect(Collectors.toMap(SysClass::getId, SysClass::getClassName, (a, b) -> a));

        List<SysUser> students = userMapper.selectList(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getRoleType, RoleType.STUDENT.name())
                        .eq(SysUser::getStatus, 1)
                        .in(SysUser::getClassId, scopedClassIds)
                        .orderByAsc(SysUser::getClassId)
                        .orderByAsc(SysUser::getUsername)
        );

        Set<Long> postedStuIds = postMapper.selectList(
                new LambdaQueryWrapper<DiscPost>()
                        .eq(DiscPost::getTopicId, topicId)
                        .in(DiscPost::getClassId, scopedClassIds)
                        .select(DiscPost::getStudentId)
        ).stream().map(DiscPost::getStudentId).collect(Collectors.toSet());

        Map<Long, Integer> totalByClass = new HashMap<>();
        Map<Long, Integer> postedByClass = new HashMap<>();
        List<TopicParticipationVO.StudentItem> unpostedList = new ArrayList<>();

        for (SysUser stu : students) {
            Long cid = stu.getClassId();
            totalByClass.merge(cid, 1, Integer::sum);
            if (postedStuIds.contains(stu.getId())) {
                postedByClass.merge(cid, 1, Integer::sum);
            } else {
                TopicParticipationVO.StudentItem item = new TopicParticipationVO.StudentItem();
                item.setStudentId(stu.getId());
                item.setUsername(stu.getUsername());
                item.setRealName(stu.getRealName());
                item.setClassId(cid);
                item.setClassName(classNameMap.getOrDefault(cid, ""));
                unpostedList.add(item);
            }
        }

        List<TopicParticipationVO.ClassStatItem> classStats = new ArrayList<>();
        for (Long cid : scopedClassIds) {
            int tot = totalByClass.getOrDefault(cid, 0);
            int pst = postedByClass.getOrDefault(cid, 0);
            TopicParticipationVO.ClassStatItem cs = new TopicParticipationVO.ClassStatItem();
            cs.setClassId(cid);
            cs.setClassName(classNameMap.getOrDefault(cid, "班级#" + cid));
            cs.setTotalStudents(tot);
            cs.setPostedStudents(pst);
            cs.setParticipationRate(tot > 0 ? Math.round(pst * 1000.0 / tot) / 10.0 : 0.0);
            classStats.add(cs);
        }

        int total = students.size();
        int posted = total - unpostedList.size();
        vo.setTotalStudents(total);
        vo.setPostedStudents(posted);
        vo.setUnpostedStudents(unpostedList.size());
        vo.setParticipationRate(total > 0 ? Math.round(posted * 1000.0 / total) / 10.0 : 0.0);
        vo.setClassStats(classStats);
        vo.setUnpostedStudentList(unpostedList);
        return vo;
    }

    // =========================================================================
    // 2. 主帖列表（置顶->精华->倒序）、发帖、点赞、二级楼中楼回复、教师管理
    // =========================================================================

    public List<DiscPostVO> listTopicPosts(Long topicId) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        DiscTopic topic = topicMapper.selectById(topicId);
        if (topic == null) {
            throw new BusinessException(404, "讨论话题不存在");
        }
        assertCanViewTopic(ctx, topic);

        List<DiscPost> posts = postMapper.selectList(
                new LambdaQueryWrapper<DiscPost>()
                        .eq(DiscPost::getTopicId, topicId)
                        .orderByDesc(DiscPost::getIsPinned)
                        .orderByDesc(DiscPost::getIsFeatured)
                        .orderByDesc(DiscPost::getCreatedAt)
                        .orderByDesc(DiscPost::getId)
        );
        return assemblePostVOs(ctx, topic, posts);
    }

    @Transactional(rollbackFor = Exception.class)
    public DiscPostVO createPost(Long topicId, PostCreateRequest req) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        DiscTopic topic = topicMapper.selectById(topicId);
        if (topic == null) {
            throw new BusinessException(404, "讨论话题不存在");
        }
        assertCanViewTopic(ctx, topic);

        if (!Integer.valueOf(1).equals(topic.getStatus())) {
            throw new BusinessException("该讨论话题已结题锁定，暂不可继续发言");
        }
        if (topic.getDeadline() != null && LocalDateTime.now().isAfter(topic.getDeadline())) {
            throw new BusinessException("该讨论话题已过发言截止时间");
        }

        SysUser student = userMapper.selectById(ctx.getUserId());
        if (student == null || student.getClassId() == null) {
            throw new BusinessException("学生账号缺少班级信息");
        }

        List<String> images = sanitizeImageUrls(req.getImageUrls());
        if (images.size() > 6) {
            throw new BusinessException("心得配图最多支持 6 张实拍照片");
        }

        DiscPost post = new DiscPost();
        post.setTopicId(topicId);
        post.setStudentId(student.getId());
        post.setClassId(student.getClassId());
        post.setContent(req.getContent().trim());
        post.setImageUrls(toJson(images));
        post.setIsPinned(0);
        post.setIsFeatured(0);
        post.setLikeCount(0);
        post.setReplyCount(0);
        postMapper.insert(post);

        topicMapper.update(null, new LambdaUpdateWrapper<DiscTopic>()
                .eq(DiscTopic::getId, topicId)
                .setSql("post_count = post_count + 1"));

        return assemblePostVOs(ctx, topic, List.of(postMapper.selectById(post.getId()))).get(0);
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> toggleLike(Long postId) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        DiscPost post = postMapper.selectById(postId);
        if (post == null) {
            throw new BusinessException(404, "目标心得帖不存在");
        }
        DiscTopic topic = topicMapper.selectById(post.getTopicId());
        if (topic == null) {
            throw new BusinessException(404, "所属话题不存在");
        }
        assertCanViewTopic(ctx, topic);

        DiscLike existing = likeMapper.selectOne(
                new LambdaQueryWrapper<DiscLike>()
                        .eq(DiscLike::getPostId, postId)
                        .eq(DiscLike::getUserId, ctx.getUserId())
        );

        boolean liked;
        if (existing != null) {
            likeMapper.deleteById(existing.getId());
            liked = false;
        } else {
            DiscLike like = new DiscLike();
            like.setPostId(postId);
            like.setUserId(ctx.getUserId());
            likeMapper.insert(like);
            liked = true;
        }

        long count = likeMapper.selectCount(new LambdaQueryWrapper<DiscLike>().eq(DiscLike::getPostId, postId));
        postMapper.update(null, new LambdaUpdateWrapper<DiscPost>()
                .eq(DiscPost::getId, postId)
                .set(DiscPost::getLikeCount, (int) count));

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("postId", postId);
        res.put("liked", liked);
        res.put("likeCount", (int) count);
        return res;
    }

    @Transactional(rollbackFor = Exception.class)
    public DiscPostVO.DiscReplyVO createReply(Long postId, ReplyCreateRequest req) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        DiscPost post = postMapper.selectById(postId);
        if (post == null) {
            throw new BusinessException(404, "目标心得帖不存在");
        }
        DiscTopic topic = topicMapper.selectById(post.getTopicId());
        if (topic == null) {
            throw new BusinessException(404, "所属话题不存在");
        }
        assertCanViewTopic(ctx, topic);

        if (!Integer.valueOf(1).equals(topic.getStatus()) && RoleType.STUDENT.name().equals(ctx.getRoleType())) {
            throw new BusinessException("该话题已结题锁定，不可继续评论");
        }

        Long normalizedParentId = null;
        Long replyToUserId = req.getReplyToUserId();
        if (req.getParentReplyId() != null) {
            DiscReply parent = replyMapper.selectById(req.getParentReplyId());
            if (parent == null || !Objects.equals(parent.getPostId(), postId)) {
                throw new BusinessException("所回复的评论不存在");
            }
            // 维持规范二级楼中楼：若回复的是二级评论，则挂到其一级父评论下，保留 replyToUserId
            normalizedParentId = parent.getParentReplyId() != null ? parent.getParentReplyId() : parent.getId();
            if (replyToUserId == null) {
                replyToUserId = parent.getUserId();
            }
        }

        String text = req.getContent().trim();
        if (text.length() > 1000) {
            throw new BusinessException("回复内容不能超过 1000 字");
        }

        DiscReply reply = new DiscReply();
        reply.setPostId(postId);
        reply.setTopicId(post.getTopicId());
        reply.setUserId(ctx.getUserId());
        reply.setRoleType(ctx.getRoleType());
        reply.setParentReplyId(normalizedParentId);
        reply.setReplyToUserId(replyToUserId);
        reply.setContent(text);
        replyMapper.insert(reply);

        long replyTotal = replyMapper.selectCount(new LambdaQueryWrapper<DiscReply>().eq(DiscReply::getPostId, postId));
        postMapper.update(null, new LambdaUpdateWrapper<DiscPost>()
                .eq(DiscPost::getId, postId)
                .set(DiscPost::getReplyCount, (int) replyTotal));

        DiscReply saved = replyMapper.selectById(reply.getId());
        SysUser author = userMapper.selectById(ctx.getUserId());
        SysUser targetUser = replyToUserId != null ? userMapper.selectById(replyToUserId) : null;

        DiscPostVO.DiscReplyVO vo = new DiscPostVO.DiscReplyVO();
        vo.setId(saved.getId());
        vo.setPostId(saved.getPostId());
        vo.setUserId(saved.getUserId());
        vo.setUserName(author != null ? author.getRealName() : "用户");
        vo.setRoleType(saved.getRoleType());
        vo.setParentReplyId(saved.getParentReplyId());
        vo.setReplyToUserId(saved.getReplyToUserId());
        vo.setReplyToUserName(targetUser != null ? targetUser.getRealName() : null);
        vo.setContent(saved.getContent());
        vo.setCanDelete(true);
        vo.setCreatedAt(saved.getCreatedAt());
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public DiscPostVO moderatePost(Long postId, PostModerateRequest req) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        DiscPost post = postMapper.selectById(postId);
        if (post == null) {
            throw new BusinessException(404, "目标心得帖不存在");
        }
        DiscTopic topic = topicMapper.selectById(post.getTopicId());
        if (topic == null) {
            throw new BusinessException(404, "所属话题不存在");
        }
        assertCanManageTopic(ctx, topic);

        LambdaUpdateWrapper<DiscPost> upd = new LambdaUpdateWrapper<DiscPost>().eq(DiscPost::getId, postId);
        boolean modified = false;
        if (req.getIsPinned() != null) {
            upd.set(DiscPost::getIsPinned, req.getIsPinned() == 1 ? 1 : 0);
            modified = true;
        }
        if (req.getIsFeatured() != null) {
            upd.set(DiscPost::getIsFeatured, req.getIsFeatured() == 1 ? 1 : 0);
            modified = true;
        }
        if (req.getTeacherComment() != null) {
            String comment = req.getTeacherComment().trim();
            if (comment.length() > 500) {
                throw new BusinessException("教师红章点评字数不能超过 500 字");
            }
            if (comment.isEmpty()) {
                upd.set(DiscPost::getTeacherComment, null);
                upd.set(DiscPost::getTeacherCommentAt, null);
            } else {
                upd.set(DiscPost::getTeacherComment, comment);
                upd.set(DiscPost::getTeacherCommentAt, LocalDateTime.now());
            }
            modified = true;
        }
        if (modified) {
            postMapper.update(null, upd);
        }
        return assemblePostVOs(ctx, topic, List.of(postMapper.selectById(postId))).get(0);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deletePost(Long postId) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        DiscPost post = postMapper.selectById(postId);
        if (post == null) {
            throw new BusinessException(404, "目标心得帖不存在");
        }
        DiscTopic topic = topicMapper.selectById(post.getTopicId());
        boolean isOwnerStudent = Objects.equals(post.getStudentId(), ctx.getUserId());
        if (!isOwnerStudent) {
            if (topic == null) throw new ForbiddenException("无权删除该心得帖");
            assertCanManageTopic(ctx, topic);
        }

        likeMapper.delete(new LambdaQueryWrapper<DiscLike>().eq(DiscLike::getPostId, postId));
        replyMapper.delete(new LambdaQueryWrapper<DiscReply>().eq(DiscReply::getPostId, postId));
        postMapper.deleteById(postId);

        if (topic != null) {
            long remaining = postMapper.selectCount(new LambdaQueryWrapper<DiscPost>().eq(DiscPost::getTopicId, topic.getId()));
            topicMapper.update(null, new LambdaUpdateWrapper<DiscTopic>()
                    .eq(DiscTopic::getId, topic.getId())
                    .set(DiscTopic::getPostCount, (int) remaining));
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteReply(Long replyId) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        DiscReply reply = replyMapper.selectById(replyId);
        if (reply == null) {
            throw new BusinessException(404, "回复不存在");
        }
        DiscTopic topic = topicMapper.selectById(reply.getTopicId());
        boolean isAuthor = Objects.equals(reply.getUserId(), ctx.getUserId());
        if (!isAuthor) {
            if (topic == null) throw new ForbiddenException("无权删除该回复");
            assertCanManageTopic(ctx, topic);
        }

        // 同时清理挂在此一级回复下的子回复
        replyMapper.delete(new LambdaQueryWrapper<DiscReply>()
                .eq(DiscReply::getId, replyId)
                .or()
                .eq(DiscReply::getParentReplyId, replyId));

        long remaining = replyMapper.selectCount(new LambdaQueryWrapper<DiscReply>().eq(DiscReply::getPostId, reply.getPostId()));
        postMapper.update(null, new LambdaUpdateWrapper<DiscPost>()
                .eq(DiscPost::getId, reply.getPostId())
                .set(DiscPost::getReplyCount, (int) remaining));
    }

    // =========================================================================
    // 3. 学生将本人心得帖一键同步至平时实践记录库 (prac_daily_log)
    // =========================================================================

    @Transactional(rollbackFor = Exception.class)
    public PracticeLogVO syncPostToPracticeLog(Long postId) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        DiscPost post = postMapper.selectById(postId);
        if (post == null) {
            throw new BusinessException(404, "目标心得帖不存在");
        }
        if (!Objects.equals(post.getStudentId(), ctx.getUserId())) {
            throw new ForbiddenException("仅允许将本人发布的讨论组心得帖同步至平时实践记录库");
        }
        DiscTopic topic = topicMapper.selectById(post.getTopicId());
        if (topic == null) {
            throw new BusinessException(404, "所属讨论话题不存在");
        }

        SysUser student = userMapper.selectById(ctx.getUserId());
        if (student == null || student.getClassId() == null) {
            throw new BusinessException("学生账号缺少班级信息");
        }

        String semCode = topic.getSemesterCode();
        SysSemester sem = semesterMapper.selectOne(
                new LambdaQueryWrapper<SysSemester>().eq(SysSemester::getSemesterCode, semCode)
        );
        String academicYear = sem != null ? sem.getAcademicYear()
                : (semCode != null && semCode.length() >= 9 ? semCode.substring(0, 9) : "2026-2027");

        String laborType = StringUtils.hasText(topic.getLaborType()) ? topic.getLaborType() : LaborType.SERVICE.name();
        String rawTitle = "心得分享：" + topic.getTitle();
        String title = rawTitle.length() > 128 ? rawTitle.substring(0, 128) : rawTitle;

        List<String> imgs = sanitizeImageUrls(parseStringList(post.getImageUrls()));

        PracDailyLog logEntity = new PracDailyLog();
        logEntity.setStudentId(student.getId());
        logEntity.setClassId(student.getClassId());
        logEntity.setAcademicYear(academicYear);
        logEntity.setSemesterCode(semCode);
        logEntity.setLinkedEventId(topic.getLinkedEventId());
        logEntity.setLaborType(laborType);
        logEntity.setTitle(title);
        logEntity.setContent(post.getContent());
        logEntity.setStageUpdates("[]");
        logEntity.setWordCount(PracticeLogService.countPureWords(post.getContent()));
        logEntity.setImageUrls(toJson(imgs));
        logEntity.setOccurDate(post.getCreatedAt() != null ? post.getCreatedAt().toLocalDate() : LocalDate.now());
        logEntity.setLocation("活动心得讨论组同步");
        dailyLogMapper.insert(logEntity);

        PracDailyLog saved = dailyLogMapper.selectById(logEntity.getId());
        SysClass sc = classMapper.selectById(student.getClassId());
        ActInternalEvent ev = saved.getLinkedEventId() != null ? eventMapper.selectById(saved.getLinkedEventId()) : null;

        PracticeLogVO vo = new PracticeLogVO();
        vo.setId(saved.getId());
        vo.setStudentId(saved.getStudentId());
        vo.setStudentUsername(student.getUsername());
        vo.setStudentName(student.getRealName());
        vo.setClassId(saved.getClassId());
        vo.setClassName(sc != null ? sc.getClassName() : "");
        vo.setAcademicYear(saved.getAcademicYear());
        vo.setSemesterCode(saved.getSemesterCode());
        vo.setLinkedEventId(saved.getLinkedEventId());
        vo.setLinkedEventTitle(ev != null ? ev.getTitle() : null);
        vo.setLaborType(saved.getLaborType());
        vo.setLaborTypeLabel(laborTypeLabel(saved.getLaborType()));
        vo.setTitle(saved.getTitle());
        vo.setContent(saved.getContent());
        vo.setStageUpdates(Collections.emptyList());
        vo.setWordCount(saved.getWordCount());
        vo.setImageUrls(imgs);
        vo.setOccurDate(saved.getOccurDate());
        vo.setLocation(saved.getLocation());
        vo.setCreatedAt(saved.getCreatedAt());
        vo.setUpdatedAt(saved.getUpdatedAt());
        return vo;
    }

    // =========================================================================
    // 4. 权限校验、VO 组装与媒体防护
    // =========================================================================

    private boolean canViewTopic(UserSessionContext ctx, DiscTopic topic) {
        String role = ctx.getRoleType();
        if (RoleType.ADMIN.name().equals(role)) {
            return true;
        }
        List<Long> targetClassIds = parseLongList(topic.getTargetClassIds());
        if (RoleType.STUDENT.name().equals(role)) {
            return ctx.getClassId() != null && targetClassIds.contains(ctx.getClassId());
        }
        if (RoleType.TEACHER.name().equals(role)) {
            if (Objects.equals(topic.getTeacherId(), ctx.getUserId())) {
                return true;
            }
            List<Long> allowed = classScopeHelper.getTeacherAllowedClassIds(ctx, topic.getSemesterCode());
            return targetClassIds.stream().anyMatch(allowed::contains);
        }
        return false;
    }

    private void assertCanViewTopic(UserSessionContext ctx, DiscTopic topic) {
        if (!canViewTopic(ctx, topic)) {
            throw new ForbiddenException("无权访问非本人所在或授课班级的讨论话题");
        }
    }

    private void assertCanManageTopic(UserSessionContext ctx, DiscTopic topic) {
        if (RoleType.ADMIN.name().equals(ctx.getRoleType())) {
            return;
        }
        if (RoleType.TEACHER.name().equals(ctx.getRoleType())
                && Objects.equals(topic.getTeacherId(), ctx.getUserId())) {
            return;
        }
        throw new ForbiddenException("仅限话题发起教师或管理员执行此管理操作");
    }

    private List<Long> validateAndSanitizeTargetClasses(UserSessionContext ctx, List<Long> rawIds, String sem) {
        if (rawIds == null || rawIds.isEmpty()) {
            throw new BusinessException("请至少选择一个参与讨论的班级");
        }
        Set<Long> unique = new LinkedHashSet<>();
        for (Long cid : rawIds) {
            if (cid == null) continue;
            classScopeHelper.assertCanAccessClass(ctx, cid, sem);
            unique.add(cid);
        }
        if (unique.isEmpty()) {
            throw new BusinessException("参与讨论的班级列表不能为空");
        }
        return new ArrayList<>(unique);
    }

    private List<DiscTopicVO> assembleTopicVOs(UserSessionContext ctx, List<DiscTopic> list) {
        if (list == null || list.isEmpty()) return Collections.emptyList();

        Set<Long> teacherIds = list.stream().map(DiscTopic::getTeacherId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> teacherMap = teacherIds.isEmpty() ? Collections.emptyMap()
                : userMapper.selectBatchIds(teacherIds).stream()
                .collect(Collectors.toMap(SysUser::getId, SysUser::getRealName, (a, b) -> a));

        Set<Long> eventIds = list.stream().map(DiscTopic::getLinkedEventId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> eventMap = eventIds.isEmpty() ? Collections.emptyMap()
                : eventMapper.selectBatchIds(eventIds).stream()
                .collect(Collectors.toMap(ActInternalEvent::getId, ActInternalEvent::getTitle, (a, b) -> a));

        Set<Long> allClassIds = new LinkedHashSet<>();
        Map<Long, List<Long>> classIdsByTopic = new HashMap<>();
        for (DiscTopic t : list) {
            List<Long> cids = parseLongList(t.getTargetClassIds());
            classIdsByTopic.put(t.getId(), cids);
            allClassIds.addAll(cids);
        }
        Map<Long, String> classNameMap = allClassIds.isEmpty() ? Collections.emptyMap()
                : classMapper.selectBatchIds(allClassIds).stream()
                .collect(Collectors.toMap(SysClass::getId, SysClass::getClassName, (a, b) -> a));

        LocalDateTime now = LocalDateTime.now();
        boolean isAdmin = RoleType.ADMIN.name().equals(ctx.getRoleType());
        List<DiscTopicVO> vos = new ArrayList<>(list.size());
        for (DiscTopic t : list) {
            List<Long> cids = classIdsByTopic.getOrDefault(t.getId(), Collections.emptyList());
            DiscTopicVO vo = new DiscTopicVO();
            vo.setId(t.getId());
            vo.setTeacherId(t.getTeacherId());
            vo.setTeacherName(teacherMap.getOrDefault(t.getTeacherId(), "任课教师"));
            vo.setSemesterCode(t.getSemesterCode());
            vo.setLinkedEventId(t.getLinkedEventId());
            vo.setLinkedEventTitle(t.getLinkedEventId() != null ? eventMap.get(t.getLinkedEventId()) : null);
            vo.setLaborType(t.getLaborType());
            vo.setLaborTypeLabel(laborTypeLabel(t.getLaborType()));
            vo.setTitle(t.getTitle());
            vo.setPromptContent(t.getPromptContent());
            vo.setTargetClassIds(cids);
            vo.setTargetClassNames(cids.stream().map(id -> classNameMap.getOrDefault(id, "班级#" + id)).toList());
            vo.setDeadline(t.getDeadline());
            vo.setDeadlinePassed(t.getDeadline() != null && now.isAfter(t.getDeadline()));
            vo.setPostCount(t.getPostCount() != null ? t.getPostCount() : 0);
            vo.setStatus(t.getStatus());
            vo.setCanManage(isAdmin || Objects.equals(t.getTeacherId(), ctx.getUserId()));
            vo.setCreatedAt(t.getCreatedAt());
            vo.setUpdatedAt(t.getUpdatedAt());
            vos.add(vo);
        }
        return vos;
    }

    private List<DiscPostVO> assemblePostVOs(UserSessionContext ctx, DiscTopic topic, List<DiscPost> posts) {
        if (posts == null || posts.isEmpty()) return Collections.emptyList();

        List<Long> postIds = posts.stream().map(DiscPost::getId).toList();
        List<DiscReply> allReplies = replyMapper.selectList(
                new LambdaQueryWrapper<DiscReply>()
                        .in(DiscReply::getPostId, postIds)
                        .orderByAsc(DiscReply::getCreatedAt)
                        .orderByAsc(DiscReply::getId)
        );

        Set<Long> likedPostIds = likeMapper.selectList(
                new LambdaQueryWrapper<DiscLike>()
                        .eq(DiscLike::getUserId, ctx.getUserId())
                        .in(DiscLike::getPostId, postIds)
                        .select(DiscLike::getPostId)
        ).stream().map(DiscLike::getPostId).collect(Collectors.toSet());

        Set<Long> userIds = new HashSet<>();
        Set<Long> classIds = new HashSet<>();
        for (DiscPost p : posts) {
            if (p.getStudentId() != null) userIds.add(p.getStudentId());
            if (p.getClassId() != null) classIds.add(p.getClassId());
        }
        for (DiscReply r : allReplies) {
            if (r.getUserId() != null) userIds.add(r.getUserId());
            if (r.getReplyToUserId() != null) userIds.add(r.getReplyToUserId());
        }

        Map<Long, SysUser> userMap = userIds.isEmpty() ? Collections.emptyMap()
                : userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, u -> u, (a, b) -> a));
        Map<Long, String> classMap = classIds.isEmpty() ? Collections.emptyMap()
                : classMapper.selectBatchIds(classIds).stream()
                .collect(Collectors.toMap(SysClass::getId, SysClass::getClassName, (a, b) -> a));

        boolean canManageTopic = RoleType.ADMIN.name().equals(ctx.getRoleType())
                || Objects.equals(topic.getTeacherId(), ctx.getUserId());

        // 按帖子组装二级楼中楼树
        Map<Long, List<DiscReply>> repliesByPost = allReplies.stream()
                .collect(Collectors.groupingBy(DiscReply::getPostId));

        List<DiscPostVO> result = new ArrayList<>(posts.size());
        for (DiscPost p : posts) {
            SysUser stu = userMap.get(p.getStudentId());
            DiscPostVO vo = new DiscPostVO();
            vo.setId(p.getId());
            vo.setTopicId(p.getTopicId());
            vo.setStudentId(p.getStudentId());
            vo.setStudentUsername(stu != null ? stu.getUsername() : "");
            vo.setStudentName(stu != null ? stu.getRealName() : "同学");
            vo.setClassId(p.getClassId());
            vo.setClassName(classMap.getOrDefault(p.getClassId(), ""));
            vo.setContent(p.getContent());
            vo.setImageUrls(parseStringList(p.getImageUrls()));
            vo.setIsPinned(p.getIsPinned());
            vo.setIsFeatured(p.getIsFeatured());
            vo.setTeacherComment(p.getTeacherComment());
            vo.setTeacherCommentAt(p.getTeacherCommentAt());
            vo.setLikeCount(p.getLikeCount() != null ? p.getLikeCount() : 0);
            vo.setReplyCount(p.getReplyCount() != null ? p.getReplyCount() : 0);
            vo.setLikedByMe(likedPostIds.contains(p.getId()));
            vo.setMine(Objects.equals(p.getStudentId(), ctx.getUserId()));
            vo.setCanDelete(canManageTopic || Objects.equals(p.getStudentId(), ctx.getUserId()));
            vo.setCreatedAt(p.getCreatedAt());

            List<DiscReply> rawReplies = repliesByPost.getOrDefault(p.getId(), Collections.emptyList());
            Map<Long, DiscPostVO.DiscReplyVO> topMap = new LinkedHashMap<>();
            List<DiscPostVO.DiscReplyVO> subList = new ArrayList<>();
            for (DiscReply r : rawReplies) {
                DiscPostVO.DiscReplyVO rvo = new DiscPostVO.DiscReplyVO();
                rvo.setId(r.getId());
                rvo.setPostId(r.getPostId());
                rvo.setUserId(r.getUserId());
                SysUser ru = userMap.get(r.getUserId());
                rvo.setUserName(ru != null ? ru.getRealName() : "用户");
                rvo.setRoleType(r.getRoleType());
                rvo.setParentReplyId(r.getParentReplyId());
                rvo.setReplyToUserId(r.getReplyToUserId());
                if (r.getReplyToUserId() != null && userMap.containsKey(r.getReplyToUserId())) {
                    rvo.setReplyToUserName(userMap.get(r.getReplyToUserId()).getRealName());
                }
                rvo.setContent(r.getContent());
                rvo.setCanDelete(canManageTopic || Objects.equals(r.getUserId(), ctx.getUserId()));
                rvo.setCreatedAt(r.getCreatedAt());

                if (r.getParentReplyId() == null) {
                    topMap.put(r.getId(), rvo);
                } else {
                    subList.add(rvo);
                }
            }
            for (DiscPostVO.DiscReplyVO sub : subList) {
                DiscPostVO.DiscReplyVO parent = topMap.get(sub.getParentReplyId());
                if (parent != null) {
                    parent.getChildren().add(sub);
                } else {
                    topMap.put(sub.getId(), sub);
                }
            }
            vo.setReplies(new ArrayList<>(topMap.values()));
            result.add(vo);
        }
        return result;
    }

    private List<String> sanitizeImageUrls(List<String> urls) {
        if (urls == null || urls.isEmpty()) return Collections.emptyList();
        List<String> out = new ArrayList<>();
        for (String u : urls) {
            if (!StringUtils.hasText(u)) continue;
            String cleaned = u.trim();
            String lower = cleaned.toLowerCase(Locale.ROOT);
            int q = lower.indexOf('?');
            String path = q >= 0 ? lower.substring(0, q) : lower;
            for (String vExt : FORBIDDEN_VIDEO_EXTS) {
                if (path.endsWith(vExt)) {
                    throw new BusinessException("讨论组仅支持纯图文心得，严禁上传或附带视频文件：" + vExt);
                }
            }
            if (!out.contains(cleaned)) {
                out.add(cleaned);
            }
        }
        return out;
    }

    private String normalizeLaborType(String raw) {
        if (!StringUtils.hasText(raw)) return null;
        String up = raw.trim().toUpperCase(Locale.ROOT);
        if ("DAILY".equals(up) || "SERVICE".equals(up) || "PRO".equals(up)) {
            return up;
        }
        throw new BusinessException("劳动类型仅支持 DAILY / SERVICE / PRO");
    }

    private String laborTypeLabel(String type) {
        if (type == null) return "综合劳动实践";
        return switch (type) {
            case "DAILY" -> "日常劳动";
            case "SERVICE" -> "服务劳动";
            case "PRO" -> "专业劳动";
            default -> "综合劳动实践";
        };
    }

    private List<Long> parseLongList(String json) {
        if (!StringUtils.hasText(json)) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<Long>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private List<String> parseStringList(String json) {
        if (!StringUtils.hasText(json)) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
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
