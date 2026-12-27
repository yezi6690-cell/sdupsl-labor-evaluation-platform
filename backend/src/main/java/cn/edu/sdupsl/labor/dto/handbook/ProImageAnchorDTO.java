package cn.edu.sdupsl.labor.dto.handbook;

import java.io.Serializable;

public class ProImageAnchorDTO implements Serializable {

    private String url;
    private Integer afterParagraph;
    private String caption;

    public ProImageAnchorDTO() {}

    public ProImageAnchorDTO(String url, Integer afterParagraph, String caption) {
        this.url = url;
        this.afterParagraph = afterParagraph;
        this.caption = caption;
    }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public Integer getAfterParagraph() { return afterParagraph; }
    public void setAfterParagraph(Integer afterParagraph) { this.afterParagraph = afterParagraph; }
    public String getCaption() { return caption; }
    public void setCaption(String caption) { this.caption = caption; }
}
