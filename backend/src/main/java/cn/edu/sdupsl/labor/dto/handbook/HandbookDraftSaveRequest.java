package cn.edu.sdupsl.labor.dto.handbook;

import java.util.ArrayList;
import java.util.List;

public class HandbookDraftSaveRequest {

    private Integer theoryFinished;
    private String theoryScreenshotUrl;
    private String theoryEssay;

    private Long dailySourceLogId;
    private String dailyTitle;
    private String dailyEssay;
    private List<String> dailyImages = new ArrayList<>();

    private Long serviceSourceLogId;
    private String serviceTitle;
    private String serviceEssay;
    private List<String> serviceImages = new ArrayList<>();

    private Long proSourceLogId;
    private String proStoryTitle;
    private String proStoryEssay;
    private List<ProImageAnchorDTO> proImages = new ArrayList<>();

    private List<ValueAddedItemDTO> valueAddedItems = new ArrayList<>();

    public Integer getTheoryFinished() { return theoryFinished; }
    public void setTheoryFinished(Integer theoryFinished) { this.theoryFinished = theoryFinished; }
    public String getTheoryScreenshotUrl() { return theoryScreenshotUrl; }
    public void setTheoryScreenshotUrl(String theoryScreenshotUrl) { this.theoryScreenshotUrl = theoryScreenshotUrl; }
    public String getTheoryEssay() { return theoryEssay; }
    public void setTheoryEssay(String theoryEssay) { this.theoryEssay = theoryEssay; }
    public Long getDailySourceLogId() { return dailySourceLogId; }
    public void setDailySourceLogId(Long dailySourceLogId) { this.dailySourceLogId = dailySourceLogId; }
    public String getDailyTitle() { return dailyTitle; }
    public void setDailyTitle(String dailyTitle) { this.dailyTitle = dailyTitle; }
    public String getDailyEssay() { return dailyEssay; }
    public void setDailyEssay(String dailyEssay) { this.dailyEssay = dailyEssay; }
    public List<String> getDailyImages() { return dailyImages; }
    public void setDailyImages(List<String> dailyImages) { this.dailyImages = dailyImages; }
    public Long getServiceSourceLogId() { return serviceSourceLogId; }
    public void setServiceSourceLogId(Long serviceSourceLogId) { this.serviceSourceLogId = serviceSourceLogId; }
    public String getServiceTitle() { return serviceTitle; }
    public void setServiceTitle(String serviceTitle) { this.serviceTitle = serviceTitle; }
    public String getServiceEssay() { return serviceEssay; }
    public void setServiceEssay(String serviceEssay) { this.serviceEssay = serviceEssay; }
    public List<String> getServiceImages() { return serviceImages; }
    public void setServiceImages(List<String> serviceImages) { this.serviceImages = serviceImages; }
    public Long getProSourceLogId() { return proSourceLogId; }
    public void setProSourceLogId(Long proSourceLogId) { this.proSourceLogId = proSourceLogId; }
    public String getProStoryTitle() { return proStoryTitle; }
    public void setProStoryTitle(String proStoryTitle) { this.proStoryTitle = proStoryTitle; }
    public String getProStoryEssay() { return proStoryEssay; }
    public void setProStoryEssay(String proStoryEssay) { this.proStoryEssay = proStoryEssay; }
    public List<ProImageAnchorDTO> getProImages() { return proImages; }
    public void setProImages(List<ProImageAnchorDTO> proImages) { this.proImages = proImages; }
    public List<ValueAddedItemDTO> getValueAddedItems() { return valueAddedItems; }
    public void setValueAddedItems(List<ValueAddedItemDTO> valueAddedItems) { this.valueAddedItems = valueAddedItems; }
}
