package cn.edu.sdupsl.labor.dto.excel;

import cn.idev.excel.annotation.ExcelProperty;
import cn.idev.excel.annotation.write.style.ColumnWidth;

public class StudentExcelRow {

    @ColumnWidth(18)
    @ExcelProperty("学号")
    private String username;

    @ColumnWidth(14)
    @ExcelProperty("姓名")
    private String realName;

    @ColumnWidth(18)
    @ExcelProperty("学院名称")
    private String deptName;

    @ColumnWidth(18)
    @ExcelProperty("专业名称")
    private String majorName;

    @ColumnWidth(22)
    @ExcelProperty("班级名称")
    private String className;

    @ColumnWidth(14)
    @ExcelProperty("入学年份")
    private String enrollYear;

    @ColumnWidth(18)
    @ExcelProperty("预计毕业日期")
    private String graduationDate;

    @ColumnWidth(16)
    @ExcelProperty("手机号")
    private String phone;

    public StudentExcelRow() {
    }

    public StudentExcelRow(String username, String realName, String deptName, String majorName,
                           String className, String enrollYear, String graduationDate, String phone) {
        this.username = username;
        this.realName = realName;
        this.deptName = deptName;
        this.majorName = majorName;
        this.className = className;
        this.enrollYear = enrollYear;
        this.graduationDate = graduationDate;
        this.phone = phone;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getDeptName() {
        return deptName;
    }

    public void setDeptName(String deptName) {
        this.deptName = deptName;
    }

    public String getMajorName() {
        return majorName;
    }

    public void setMajorName(String majorName) {
        this.majorName = majorName;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getEnrollYear() {
        return enrollYear;
    }

    public void setEnrollYear(String enrollYear) {
        this.enrollYear = enrollYear;
    }

    public String getGraduationDate() {
        return graduationDate;
    }

    public void setGraduationDate(String graduationDate) {
        this.graduationDate = graduationDate;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}
