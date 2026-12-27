package cn.edu.sdupsl.labor.vo.excel;

import java.util.ArrayList;
import java.util.List;

public class ExcelImportReportVO {

    private int totalCount;
    private int successCount;
    private int failCount;
    private int createdCount;
    private int updatedCount;
    private List<ErrorRow> errorRows = new ArrayList<>();

    public static class ErrorRow {
        private int rowNum;
        private String username;
        private String reason;

        public ErrorRow() {
        }

        public ErrorRow(int rowNum, String username, String reason) {
            this.rowNum = rowNum;
            this.username = username != null ? username : "";
            this.reason = reason;
        }

        public int getRowNum() {
            return rowNum;
        }

        public void setRowNum(int rowNum) {
            this.rowNum = rowNum;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }

    public void addError(int rowNum, String username, String reason) {
        this.errorRows.add(new ErrorRow(rowNum, username, reason));
    }

    public int getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(int totalCount) {
        this.totalCount = totalCount;
    }

    public int getSuccessCount() {
        return successCount;
    }

    public void setSuccessCount(int successCount) {
        this.successCount = successCount;
    }

    public int getFailCount() {
        return failCount;
    }

    public void setFailCount(int failCount) {
        this.failCount = failCount;
    }

    public int getCreatedCount() {
        return createdCount;
    }

    public void setCreatedCount(int createdCount) {
        this.createdCount = createdCount;
    }

    public int getUpdatedCount() {
        return updatedCount;
    }

    public void setUpdatedCount(int updatedCount) {
        this.updatedCount = updatedCount;
    }

    public List<ErrorRow> getErrorRows() {
        return errorRows;
    }

    public void setErrorRows(List<ErrorRow> errorRows) {
        this.errorRows = errorRows;
    }
}
