package cn.edu.sdupsl.labor.vo.discussion;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class DiscPostVO {

    private Long id;
    private Long topicId;
    private Long studentId;
    private String studentUsername;
    private String studentName;
    private Long classId;
    private String className;
    private String content;
    private List<String> imageUrls;
    private Integer isPinned;
    private Integer isFeatured;
    private String teacherComment;
    private LocalDateTime teacherCommentAt;
    private int likeCount;
    private int replyCount;
    private boolean likedByMe;
    private boolean isMine;
    private boolean canDelete;
    private List<DiscReplyVO> replies;
    private LocalDateTime createdAt;

    public static class DiscReplyVO {
        private Long id;
        private Long postId;
        private Long userId;
        private String userName;
        private String roleType;
        private Long parentReplyId;
        private Long replyToUserId;
        private String replyToUserName;
        private String content;
        private boolean canDelete;
        private LocalDateTime createdAt;
        private List<DiscReplyVO> children = new ArrayList<>();

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getPostId() { return postId; }
        public void setPostId(Long postId) { this.postId = postId; }
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getUserName() { return userName; }
        public void setUserName(String userName) { this.userName = userName; }
        public String getRoleType() { return roleType; }
        public void setRoleType(String roleType) { this.roleType = roleType; }
        public Long getParentReplyId() { return parentReplyId; }
        public void setParentReplyId(Long parentReplyId) { this.parentReplyId = parentReplyId; }
        public Long getReplyToUserId() { return replyToUserId; }
        public void setReplyToUserId(Long replyToUserId) { this.replyToUserId = replyToUserId; }
        public String getReplyToUserName() { return replyToUserName; }
        public void setReplyToUserName(String replyToUserName) { this.replyToUserName = replyToUserName; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public boolean isCanDelete() { return canDelete; }
        public void setCanDelete(boolean canDelete) { this.canDelete = canDelete; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public List<DiscReplyVO> getChildren() { return children; }
        public void setChildren(List<DiscReplyVO> children) { this.children = children; }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTopicId() { return topicId; }
    public void setTopicId(Long topicId) { this.topicId = topicId; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public String getStudentUsername() { return studentUsername; }
    public void setStudentUsername(String studentUsername) { this.studentUsername = studentUsername; }
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public List<String> getImageUrls() { return imageUrls; }
    public void setImageUrls(List<String> imageUrls) { this.imageUrls = imageUrls; }
    public Integer getIsPinned() { return isPinned; }
    public void setIsPinned(Integer isPinned) { this.isPinned = isPinned; }
    public Integer getIsFeatured() { return isFeatured; }
    public void setIsFeatured(Integer isFeatured) { this.isFeatured = isFeatured; }
    public String getTeacherComment() { return teacherComment; }
    public void setTeacherComment(String teacherComment) { this.teacherComment = teacherComment; }
    public LocalDateTime getTeacherCommentAt() { return teacherCommentAt; }
    public void setTeacherCommentAt(LocalDateTime teacherCommentAt) { this.teacherCommentAt = teacherCommentAt; }
    public int getLikeCount() { return likeCount; }
    public void setLikeCount(int likeCount) { this.likeCount = likeCount; }
    public int getReplyCount() { return replyCount; }
    public void setReplyCount(int replyCount) { this.replyCount = replyCount; }
    public boolean isLikedByMe() { return likedByMe; }
    public void setLikedByMe(boolean likedByMe) { this.likedByMe = likedByMe; }
    public boolean isMine() { return isMine; }
    public void setMine(boolean mine) { isMine = mine; }
    public boolean isCanDelete() { return canDelete; }
    public void setCanDelete(boolean canDelete) { this.canDelete = canDelete; }
    public List<DiscReplyVO> getReplies() { return replies; }
    public void setReplies(List<DiscReplyVO> replies) { this.replies = replies; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
