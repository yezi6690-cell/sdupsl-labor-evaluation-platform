package cn.edu.sdupsl.labor.service;

import cn.edu.sdupsl.labor.common.api.PageResponse;
import cn.edu.sdupsl.labor.common.enums.ClassLifecycleStatus;
import cn.edu.sdupsl.labor.common.enums.RoleType;
import cn.edu.sdupsl.labor.entity.SysClass;
import cn.edu.sdupsl.labor.entity.SysDepartment;
import cn.edu.sdupsl.labor.entity.SysUser;
import cn.edu.sdupsl.labor.mapper.SysClassMapper;
import cn.edu.sdupsl.labor.mapper.SysDepartmentMapper;
import cn.edu.sdupsl.labor.mapper.SysUserMapper;
import cn.edu.sdupsl.labor.security.annotation.TeacherClassScope;
import cn.edu.sdupsl.labor.vo.teacher.StudentRosterVO;
import cn.edu.sdupsl.labor.vo.teacher.TeacherClassVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class TeacherRosterService {

    private final SysClassMapper sysClassMapper;
    private final SysDepartmentMapper sysDepartmentMapper;
    private final SysUserMapper sysUserMapper;

    public TeacherRosterService(
            SysClassMapper sysClassMapper,
            SysDepartmentMapper sysDepartmentMapper,
            SysUserMapper sysUserMapper) {
        this.sysClassMapper = sysClassMapper;
        this.sysDepartmentMapper = sysDepartmentMapper;
        this.sysUserMapper = sysUserMapper;
    }

    /**
     * 获取当前教师在指定学期所绑定的授课班级列表及各班人数统计。
     * 由 @TeacherClassScope 自动注入底层 SQL 行级隔离；若该教师未绑定任何班级，安全返回空列表。
     */
    @TeacherClassScope(semesterParam = "semesterCode")
    public List<TeacherClassVO> listMyClasses(String semesterCode) {
        List<SysClass> classes = sysClassMapper.selectList(
                new LambdaQueryWrapper<SysClass>()
                        .orderByDesc(SysClass::getEnrollYear)
                        .orderByAsc(SysClass::getId)
        );
        if (classes.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, String> deptMap = sysDepartmentMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysDepartment::getId, SysDepartment::getDeptName));

        List<Long> classIds = classes.stream().map(SysClass::getId).toList();
        List<SysUser> students = sysUserMapper.selectList(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getRoleType, RoleType.STUDENT.name())
                        .in(SysUser::getClassId, classIds)
        );
        Map<Long, Long> countMap = students.stream()
                .filter(u -> u.getClassId() != null)
                .collect(Collectors.groupingBy(SysUser::getClassId, Collectors.counting()));

        List<TeacherClassVO> result = new ArrayList<>(classes.size());
        for (SysClass c : classes) {
            TeacherClassVO vo = new TeacherClassVO();
            vo.setClassId(c.getId());
            vo.setClassName(c.getClassName());
            vo.setMajorName(c.getMajorName());
            vo.setDeptId(c.getDeptId());
            vo.setDeptName(deptMap.get(c.getDeptId()));
            vo.setEnrollYear(c.getEnrollYear());
            vo.setGraduationDate(c.getGraduationDate());
            vo.setArchiveExpireDate(c.getArchiveExpireDate());
            vo.setLifecycleStatus(c.getLifecycleStatus());
            vo.setLifecycleStatusLabel(ClassLifecycleStatus.labelOf(c.getLifecycleStatus()));
            vo.setSemesterCode(semesterCode);
            vo.setStudentCount(countMap.getOrDefault(c.getId(), 0L));
            result.add(vo);
        }
        return result;
    }

    /**
     * 分页查询指定所辖班级的学生花名册。
     * 若 classId 不属于当前教师所辖班级，@TeacherClassScope 直接拦截抛出 403 ForbiddenException。
     */
    @TeacherClassScope(classIdParam = "classId", semesterParam = "semesterCode")
    public PageResponse<StudentRosterVO> pageClassStudents(
            Long classId, String semesterCode, long page, long size, String keyword) {
        SysClass sysClass = sysClassMapper.selectById(classId);
        String className = sysClass != null ? sysClass.getClassName() : null;

        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRoleType, RoleType.STUDENT.name())
                .eq(SysUser::getClassId, classId);

        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(SysUser::getUsername, kw)
                    .or()
                    .like(SysUser::getRealName, kw)
                    .or()
                    .like(SysUser::getPhone, kw));
        }
        wrapper.orderByAsc(SysUser::getUsername);

        Page<SysUser> mpPage = sysUserMapper.selectPage(new Page<>(page, size), wrapper);
        List<StudentRosterVO> voList = mpPage.getRecords().stream().map(u -> {
            StudentRosterVO vo = new StudentRosterVO();
            vo.setId(u.getId());
            vo.setUsername(u.getUsername());
            vo.setRealName(u.getRealName());
            vo.setClassId(u.getClassId());
            vo.setClassName(className);
            vo.setPhone(u.getPhone());
            vo.setAvatarUrl(u.getAvatarUrl());
            vo.setStatus(u.getStatus());
            vo.setCreatedAt(u.getCreatedAt());
            return vo;
        }).toList();

        return new PageResponse<>(mpPage.getTotal(), mpPage.getCurrent(), mpPage.getSize(), voList);
    }
}
