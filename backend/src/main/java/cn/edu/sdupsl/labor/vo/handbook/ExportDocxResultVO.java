package cn.edu.sdupsl.labor.vo.handbook;

public class ExportDocxResultVO {

    private Long handbookId;
    private String fileName;
    private String downloadUrl;
    private String objectKey;
    private String contentHash;
    private String docxSha256;
    private boolean cacheHit;
    private long fileSize;

    public Long getHandbookId() { return handbookId; }
    public void setHandbookId(Long handbookId) { this.handbookId = handbookId; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getDownloadUrl() { return downloadUrl; }
    public void setDownloadUrl(String downloadUrl) { this.downloadUrl = downloadUrl; }
    public String getObjectKey() { return objectKey; }
    public void setObjectKey(String objectKey) { this.objectKey = objectKey; }
    public String getContentHash() { return contentHash; }
    public void setContentHash(String contentHash) { this.contentHash = contentHash; }
    public String getDocxSha256() { return docxSha256; }
    public void setDocxSha256(String docxSha256) { this.docxSha256 = docxSha256; }
    public boolean isCacheHit() { return cacheHit; }
    public void setCacheHit(boolean cacheHit) { this.cacheHit = cacheHit; }
    public long getFileSize() { return fileSize; }
    public void setFileSize(long fileSize) { this.fileSize = fileSize; }
}
