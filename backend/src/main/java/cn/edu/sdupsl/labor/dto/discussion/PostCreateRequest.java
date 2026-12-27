package cn.edu.sdupsl.labor.dto.discussion;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public class PostCreateRequest {

    @NotBlank(message = "心得正文不能为空")
    private String content;

    private List<String> imageUrls;

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public List<String> getImageUrls() { return imageUrls; }
    public void setImageUrls(List<String> imageUrls) { this.imageUrls = imageUrls; }
}
