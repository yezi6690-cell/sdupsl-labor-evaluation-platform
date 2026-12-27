package cn.edu.sdupsl.labor.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.time.LocalDateTime;

@TableName("edu_resource_progress")
public class EduResourceProgress implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long resourceId;
    private Long studentId;
    private Long classId;
    private Integer viewTimes;
    private LocalDateTime firstLearnedAt;
    private LocalDateTime lastLearnedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getResourceId() { return resourceId; }
    public void setResourceId(Long resourceId) { this.resourceId = resourceId; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }
    public Integer getViewTimes() { return viewTimes; }
    public void setViewTimes(Integer viewTimes) { this.viewTimes = viewTimes; }
    public LocalDateTime getFirstLearnedAt() { return firstLearnedAt; }
    public void setFirstLearnedAt(LocalDateTime firstLearnedAt) { this.firstLearnedAt = firstLearnedAt; }
    public LocalDateTime getLastLearnedAt() { return lastLearnedAt; }
    public void setLastLearnedAt(LocalDateTime lastLearnedAt) { this.lastLearnedAt = lastLearnedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
