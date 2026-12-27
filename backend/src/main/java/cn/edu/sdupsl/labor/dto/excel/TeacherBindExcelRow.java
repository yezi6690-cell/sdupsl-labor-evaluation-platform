package cn.edu.sdupsl.labor.dto.excel;

import cn.idev.excel.annotation.ExcelProperty;
import cn.idev.excel.annotation.write.style.ColumnWidth;

public class TeacherBindExcelRow {

    @ColumnWidth(16)
    @ExcelProperty("工号")
    private String username;

    @ColumnWidth(14)
    @ExcelProperty("姓名")
    private String realName;

    @ColumnWidth(18)
    @ExcelProperty("所属学院")
    private String deptName;

    @ColumnWidth(16)
    @ExcelProperty("手机号")
    private String phone;

    @ColumnWidth(16)
    @ExcelProperty("学期编码")
    private String semesterCode;

    @ColumnWidth(38)
    @ExcelProperty("授课班级名称")
    private String classNames;

    public TeacherBindExcelRow() {
    }

    public TeacherBindExcelRow(String username, String realName, String deptName,
                               String phone, String semesterCode, String classNames) {
        this.username = username;
        this.realName = realName;
        this.deptName = deptName;
        this.phone = phone;
        this.semesterCode = semesterCode;
        this.classNames = classNames;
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

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getSemesterCode() {
        return semesterCode;
    }

    public void setSemesterCode(String semesterCode) {
        this.semesterCode = semesterCode;
    }

    public String getClassNames() {
        return classNames;
    }

    public void setClassNames(String classNames) {
        this.classNames = classNames;
    }
}
