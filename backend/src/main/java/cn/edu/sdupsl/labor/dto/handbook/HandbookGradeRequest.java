package cn.edu.sdupsl.labor.dto.handbook;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.Map;

public class HandbookGradeRequest {

    @NotNull(message = "理论学习得分不能为空")
    private BigDecimal scoreTheory;

    @NotNull(message = "日常劳动得分不能为空")
    private BigDecimal scoreDaily;

    @NotNull(message = "服务劳动得分不能为空")
    private BigDecimal scoreService;

    @NotNull(message = "专业劳动得分不能为空")
    private BigDecimal scorePro;

    @NotNull(message = "个人增值评价得分不能为空")
    private BigDecimal scoreValueAdded;

    private Map<String, String> sectionComments;

    private String overallComment;

    public BigDecimal getScoreTheory() { return scoreTheory; }
    public void setScoreTheory(BigDecimal scoreTheory) { this.scoreTheory = scoreTheory; }
    public BigDecimal getScoreDaily() { return scoreDaily; }
    public void setScoreDaily(BigDecimal scoreDaily) { this.scoreDaily = scoreDaily; }
    public BigDecimal getScoreService() { return scoreService; }
    public void setScoreService(BigDecimal scoreService) { this.scoreService = scoreService; }
    public BigDecimal getScorePro() { return scorePro; }
    public void setScorePro(BigDecimal scorePro) { this.scorePro = scorePro; }
    public BigDecimal getScoreValueAdded() { return scoreValueAdded; }
    public void setScoreValueAdded(BigDecimal scoreValueAdded) { this.scoreValueAdded = scoreValueAdded; }
    public Map<String, String> getSectionComments() { return sectionComments; }
    public void setSectionComments(Map<String, String> sectionComments) { this.sectionComments = sectionComments; }
    public String getOverallComment() { return overallComment; }
    public void setOverallComment(String overallComment) { this.overallComment = overallComment; }
}
