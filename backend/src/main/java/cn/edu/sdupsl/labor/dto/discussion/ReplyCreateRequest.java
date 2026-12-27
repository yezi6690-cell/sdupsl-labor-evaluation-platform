package cn.edu.sdupsl.labor.dto.discussion;

import jakarta.validation.constraints.NotBlank;

public class ReplyCreateRequest {

    private Long parentReplyId;
    private Long replyToUserId;

    @NotBlank(message = "回复内容不能为空")
    private String content;

    public Long getParentReplyId() { return parentReplyId; }
    public void setParentReplyId(Long parentReplyId) { this.parentReplyId = parentReplyId; }
    public Long getReplyToUserId() { return replyToUserId; }
    public void setReplyToUserId(Long replyToUserId) { this.replyToUserId = replyToUserId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
}
