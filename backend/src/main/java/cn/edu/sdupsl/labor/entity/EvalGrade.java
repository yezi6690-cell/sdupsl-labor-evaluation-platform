package cn.edu.sdupsl.labor.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("eval_grade")
public class EvalGrade implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long handbookId;
    private Long teacherId;
    private BigDecimal scoreTheory;
    private BigDecimal scoreDaily;
    private BigDecimal scoreService;
    private BigDecimal scorePro;
    private BigDecimal scoreValueAdded;
    private BigDecimal scorePracticeSum;
    private BigDecimal scoreTotal;
    private String sectionComments;
    private String overallComment;
    private LocalDateTime gradedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getHandbookId() { return handbookId; }
    public void setHandbookId(Long handbookId) { this.handbookId = handbookId; }
    public Long getTeacherId() { return teacherId; }
    public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }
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
    public BigDecimal getScorePracticeSum() { return scorePracticeSum; }
    public void setScorePracticeSum(BigDecimal scorePracticeSum) { this.scorePracticeSum = scorePracticeSum; }
    public BigDecimal getScoreTotal() { return scoreTotal; }
    public void setScoreTotal(BigDecimal scoreTotal) { this.scoreTotal = scoreTotal; }
    public String getSectionComments() { return sectionComments; }
    public void setSectionComments(String sectionComments) { this.sectionComments = sectionComments; }
    public String getOverallComment() { return overallComment; }
    public void setOverallComment(String overallComment) { this.overallComment = overallComment; }
    public LocalDateTime getGradedAt() { return gradedAt; }
    public void setGradedAt(LocalDateTime gradedAt) { this.gradedAt = gradedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
