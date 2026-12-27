package cn.edu.sdupsl.labor.dto.handbook;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class ValueAddedItemDTO implements Serializable {

    private Long id;
    private String category;
    private String itemTitle;
    private List<String> proofImages = new ArrayList<>();
    private String remark;
    private Integer sortNo;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getItemTitle() { return itemTitle; }
    public void setItemTitle(String itemTitle) { this.itemTitle = itemTitle; }
    public List<String> getProofImages() { return proofImages; }
    public void setProofImages(List<String> proofImages) { this.proofImages = proofImages; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public Integer getSortNo() { return sortNo; }
    public void setSortNo(Integer sortNo) { this.sortNo = sortNo; }
}
