package cn.edu.sdupsl.labor.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import cn.edu.sdupsl.labor.common.api.ApiResponse;
import cn.edu.sdupsl.labor.common.api.PageResponse;
import cn.edu.sdupsl.labor.dto.discussion.PostCreateRequest;
import cn.edu.sdupsl.labor.dto.discussion.PostModerateRequest;
import cn.edu.sdupsl.labor.dto.discussion.ReplyCreateRequest;
import cn.edu.sdupsl.labor.dto.discussion.TopicSaveRequest;
import cn.edu.sdupsl.labor.security.annotation.CheckClassActive;
import cn.edu.sdupsl.labor.service.DiscussionCommunityService;
import cn.edu.sdupsl.labor.vo.discussion.DiscPostVO;
import cn.edu.sdupsl.labor.vo.discussion.DiscTopicVO;
import cn.edu.sdupsl.labor.vo.discussion.TopicParticipationVO;
import cn.edu.sdupsl.labor.vo.log.PracticeLogVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class SdupslDiscussionController {

    private final DiscussionCommunityService discSvc;

    public SdupslDiscussionController(DiscussionCommunityService discSvc) {
        this.discSvc = discSvc;
    }

    // =========================================================================
    // 1. 话题管理与可见话题列表
    // =========================================================================

    @SaCheckLogin
    @GetMapping("/api/v1/discussions/topics")
    public ApiResponse<PageResponse<DiscTopicVO>> listTopics(
            @RequestParam(required = false) String semesterCode,
            @RequestParam(required = false) Long linkedEventId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "12") long size) {
        return ApiResponse.ok(discSvc.pageVisibleTopics(semesterCode, linkedEventId, keyword, page, size));
    }

    @SaCheckRole(value = {"TEACHER", "ADMIN"}, mode = SaMode.OR)
    @PostMapping("/api/v1/discussions/topics")
    public ApiResponse<DiscTopicVO> createTopic(@Valid @RequestBody TopicSaveRequest body) {
        return ApiResponse.ok("讨论话题发布成功", discSvc.createTopic(body));
    }

    @SaCheckRole(value = {"TEACHER", "ADMIN"}, mode = SaMode.OR)
    @PutMapping("/api/v1/discussions/topics/{id}")
    public ApiResponse<DiscTopicVO> updateTopic(
            @PathVariable Long id,
            @Valid @RequestBody TopicSaveRequest body) {
        return ApiResponse.ok("讨论话题已更新", discSvc.updateTopic(id, body));
    }

    @SaCheckRole(value = {"TEACHER", "ADMIN"}, mode = SaMode.OR)
    @DeleteMapping("/api/v1/discussions/topics/{id}")
    public ApiResponse<Void> deleteTopic(@PathVariable Long id) {
        discSvc.deleteTopic(id);
        return ApiResponse.ok("讨论话题已删除", null);
    }

    @SaCheckRole(value = {"TEACHER", "ADMIN"}, mode = SaMode.OR)
    @GetMapping("/api/v1/discussions/topics/{topicId}/participation")
    public ApiResponse<TopicParticipationVO> getParticipation(@PathVariable Long topicId) {
        return ApiResponse.ok(discSvc.getTopicParticipation(topicId));
    }

    // =========================================================================
    // 2. 心得主帖、点赞、楼中楼回复、教师置顶加精红章点评与一键同步日志
    // =========================================================================

    @SaCheckLogin
    @GetMapping("/api/v1/discussions/topics/{topicId}/posts")
    public ApiResponse<List<DiscPostVO>> listPosts(@PathVariable Long topicId) {
        return ApiResponse.ok(discSvc.listTopicPosts(topicId));
    }

    @SaCheckRole("STUDENT")
    @CheckClassActive
    @PostMapping("/api/v1/discussions/topics/{topicId}/posts")
    public ApiResponse<DiscPostVO> publishPost(
            @PathVariable Long topicId,
            @Valid @RequestBody PostCreateRequest body) {
        return ApiResponse.ok("心得发布成功", discSvc.createPost(topicId, body));
    }

    @SaCheckLogin
    @CheckClassActive
    @PostMapping("/api/v1/discussions/posts/{postId}/like")
    public ApiResponse<Map<String, Object>> togglePostLike(@PathVariable Long postId) {
        return ApiResponse.ok(discSvc.toggleLike(postId));
    }

    @SaCheckLogin
    @CheckClassActive
    @PostMapping("/api/v1/discussions/posts/{postId}/replies")
    public ApiResponse<DiscPostVO.DiscReplyVO> createReply(
            @PathVariable Long postId,
            @Valid @RequestBody ReplyCreateRequest body) {
        return ApiResponse.ok("回复发表成功", discSvc.createReply(postId, body));
    }

    @SaCheckRole(value = {"TEACHER", "ADMIN"}, mode = SaMode.OR)
    @PutMapping("/api/v1/discussions/posts/{postId}/moderate")
    public ApiResponse<DiscPostVO> moderatePost(
            @PathVariable Long postId,
            @RequestBody PostModerateRequest body) {
        return ApiResponse.ok("帖子管理设置已更新", discSvc.moderatePost(postId, body));
    }

    @SaCheckLogin
    @CheckClassActive
    @DeleteMapping("/api/v1/discussions/posts/{postId}")
    public ApiResponse<Void> deletePost(@PathVariable Long postId) {
        discSvc.deletePost(postId);
        return ApiResponse.ok("帖子已删除", null);
    }

    @SaCheckLogin
    @CheckClassActive
    @DeleteMapping("/api/v1/discussions/replies/{replyId}")
    public ApiResponse<Void> deleteReply(@PathVariable Long replyId) {
        discSvc.deleteReply(replyId);
        return ApiResponse.ok("回复已删除", null);
    }

    @SaCheckRole("STUDENT")
    @CheckClassActive
    @PostMapping("/api/v1/student/discussions/posts/{postId}/sync-to-log")
    public ApiResponse<PracticeLogVO> syncToPracticeLog(@PathVariable Long postId) {
        return ApiResponse.ok("已同步创建平时实践记录", discSvc.syncPostToPracticeLog(postId));
    }
}
