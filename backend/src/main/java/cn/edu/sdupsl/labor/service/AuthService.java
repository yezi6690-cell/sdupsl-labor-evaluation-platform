package cn.edu.sdupsl.labor.service;

import cn.dev33.satoken.stp.StpUtil;
import cn.edu.sdupsl.labor.common.enums.ClassLifecycleStatus;
import cn.edu.sdupsl.labor.common.enums.RoleType;
import cn.edu.sdupsl.labor.common.exception.BusinessException;
import cn.edu.sdupsl.labor.common.exception.ForbiddenException;
import cn.edu.sdupsl.labor.dto.auth.ChangePasswordRequest;
import cn.edu.sdupsl.labor.dto.auth.LoginRequest;
import cn.edu.sdupsl.labor.dto.auth.UpdateProfileRequest;
import cn.edu.sdupsl.labor.entity.RelTeacherClass;
import cn.edu.sdupsl.labor.entity.SysClass;
import cn.edu.sdupsl.labor.entity.SysDepartment;
import cn.edu.sdupsl.labor.entity.SysSemester;
import cn.edu.sdupsl.labor.entity.SysUser;
import cn.edu.sdupsl.labor.mapper.RelTeacherClassMapper;
import cn.edu.sdupsl.labor.mapper.SysClassMapper;
import cn.edu.sdupsl.labor.mapper.SysDepartmentMapper;
import cn.edu.sdupsl.labor.mapper.SysSemesterMapper;
import cn.edu.sdupsl.labor.mapper.SysUserMapper;
import cn.edu.sdupsl.labor.security.ClassScopeHelper;
import cn.edu.sdupsl.labor.vo.auth.LoginResponse;
import cn.edu.sdupsl.labor.vo.auth.MeResponse;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final SysUserMapper sysUserMapper;
    private final SysDepartmentMapper sysDepartmentMapper;
    private final SysClassMapper sysClassMapper;
    private final SysSemesterMapper sysSemesterMapper;
    private final RelTeacherClassMapper relTeacherClassMapper;
    private final PasswordEncoder passwordEncoder;
    private final ClassScopeHelper classScopeHelper;

    public AuthService(
            SysUserMapper sysUserMapper,
            SysDepartmentMapper sysDepartmentMapper,
            SysClassMapper sysClassMapper,
            SysSemesterMapper sysSemesterMapper,
            RelTeacherClassMapper relTeacherClassMapper,
            PasswordEncoder passwordEncoder,
            ClassScopeHelper classScopeHelper) {
        this.sysUserMapper = sysUserMapper;
        this.sysDepartmentMapper = sysDepartmentMapper;
        this.sysClassMapper = sysClassMapper;
        this.sysSemesterMapper = sysSemesterMapper;
        this.relTeacherClassMapper = relTeacherClassMapper;
        this.passwordEncoder = passwordEncoder;
        this.classScopeHelper = classScopeHelper;
    }

    public LoginResponse login(LoginRequest request) {
        String username = request.getUsername().trim();
        SysUser user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username)
        );
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(400, "账号或密码错误");
        }
        if (!Objects.equals(user.getStatus(), 1)) {
            throw new ForbiddenException("当前账号已被禁用，请联系系统管理员");
        }

        StpUtil.login(user.getId());
        classScopeHelper.buildAndCacheSessionContext(user);

        LoginResponse resp = new LoginResponse();
        resp.setTokenName(StpUtil.getTokenName());
        resp.setTokenValue(StpUtil.getTokenValue());
        resp.setUserId(user.getId());
        resp.setUsername(user.getUsername());
        resp.setRealName(user.getRealName());
        resp.setRoleType(user.getRoleType());
        resp.setMustChangePwd(user.getMustChangePwd());
        return resp;
    }

    public MeResponse getCurrentUserDetail() {
        StpUtil.checkLogin();
        Long userId = StpUtil.getLoginIdAsLong();
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || !Objects.equals(user.getStatus(), 1)) {
            StpUtil.logout();
            throw new BusinessException(401, "账号不存在或已被禁用");
        }

        List<SysSemester> allSemesters = sysSemesterMapper.selectList(
                new LambdaQueryWrapper<SysSemester>()
                        .orderByDesc(SysSemester::getIsCurrent)
                        .orderByDesc(SysSemester::getSemesterCode)
        );
        SysSemester currentSemester = allSemesters.stream()
                .filter(s -> Objects.equals(s.getIsCurrent(), 1))
                .findFirst()
                .orElse(allSemesters.isEmpty() ? null : allSemesters.get(0));
        String currentSemCode = currentSemester != null ? currentSemester.getSemesterCode() : null;

        MeResponse resp = new MeResponse();
        resp.setId(user.getId());
        resp.setUsername(user.getUsername());
        resp.setRealName(user.getRealName());
        resp.setRoleType(user.getRoleType());
        resp.setRoleLabel(RoleType.isValid(user.getRoleType())
                ? RoleType.valueOf(user.getRoleType()).getLabel()
                : user.getRoleType());
        resp.setDeptId(user.getDeptId());
        resp.setClassId(user.getClassId());
        resp.setPhone(user.getPhone());
        resp.setAvatarUrl(user.getAvatarUrl());
        resp.setMustChangePwd(user.getMustChangePwd());
        resp.setStatus(user.getStatus());
        resp.setCurrentSemester(currentSemester);
        resp.setAllSemesters(allSemesters);

        if (user.getDeptId() != null) {
            SysDepartment dept = sysDepartmentMapper.selectById(user.getDeptId());
            if (dept != null) {
                resp.setDeptName(dept.getDeptName());
            }
        }

        if (RoleType.STUDENT.name().equals(user.getRoleType()) && user.getClassId() != null) {
            SysClass sysClass = sysClassMapper.selectById(user.getClassId());
            if (sysClass != null) {
                resp.setClassName(sysClass.getClassName());
                if (resp.getDeptName() == null && sysClass.getDeptId() != null) {
                    SysDepartment classDept = sysDepartmentMapper.selectById(sysClass.getDeptId());
                    if (classDept != null) {
                        resp.setDeptId(classDept.getId());
                        resp.setDeptName(classDept.getDeptName());
                    }
                }
                MeResponse.StudentClassInfo classInfo = new MeResponse.StudentClassInfo();
                classInfo.setClassId(sysClass.getId());
                classInfo.setClassName(sysClass.getClassName());
                classInfo.setMajorName(sysClass.getMajorName());
                classInfo.setEnrollYear(sysClass.getEnrollYear());
                classInfo.setGraduationDate(sysClass.getGraduationDate());
                classInfo.setArchiveExpireDate(sysClass.getArchiveExpireDate());
                classInfo.setLifecycleStatus(sysClass.getLifecycleStatus());
                classInfo.setLifecycleStatusLabel(ClassLifecycleStatus.labelOf(sysClass.getLifecycleStatus()));
                resp.setStudentClass(classInfo);
            }
        }

        if (RoleType.TEACHER.name().equals(user.getRoleType())) {
            List<RelTeacherClass> bindings = relTeacherClassMapper.selectList(
                    new LambdaQueryWrapper<RelTeacherClass>()
                            .eq(RelTeacherClass::getTeacherId, user.getId())
                            .eq(RelTeacherClass::getIsActive, 1)
                            .orderByDesc(RelTeacherClass::getSemesterCode)
                            .orderByAsc(RelTeacherClass::getClassId)
            );
            if (bindings.isEmpty()) {
                resp.setAllowedClasses(Collections.emptyList());
            } else {
                List<Long> classIds = bindings.stream().map(RelTeacherClass::getClassId).distinct().toList();
                Map<Long, SysClass> classMap = sysClassMapper.selectBatchIds(classIds).stream()
                        .collect(Collectors.toMap(SysClass::getId, Function.identity()));
                Map<Long, String> deptMap = sysDepartmentMapper.selectList(null).stream()
                        .collect(Collectors.toMap(SysDepartment::getId, SysDepartment::getDeptName));

                List<MeResponse.AllowedClassVO> allowedList = new ArrayList<>();
                for (RelTeacherClass rel : bindings) {
                    SysClass c = classMap.get(rel.getClassId());
                    if (c == null) {
                        continue;
                    }
                    MeResponse.AllowedClassVO vo = new MeResponse.AllowedClassVO();
                    vo.setClassId(c.getId());
                    vo.setClassName(c.getClassName());
                    vo.setMajorName(c.getMajorName());
                    vo.setDeptId(c.getDeptId());
                    vo.setDeptName(deptMap.get(c.getDeptId()));
                    vo.setEnrollYear(c.getEnrollYear());
                    vo.setLifecycleStatus(c.getLifecycleStatus());
                    vo.setLifecycleStatusLabel(ClassLifecycleStatus.labelOf(c.getLifecycleStatus()));
                    vo.setSemesterCode(rel.getSemesterCode());
                    vo.setCurrentSemester(Objects.equals(rel.getSemesterCode(), currentSemCode));
                    allowedList.add(vo);
                }
                resp.setAllowedClasses(allowedList);
            }
        }

        return resp;
    }

    @Transactional(rollbackFor = Exception.class)
    public void changePassword(ChangePasswordRequest request) {
        StpUtil.checkLogin();
        Long userId = StpUtil.getLoginIdAsLong();
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(401, "用户不存在");
        }
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash())) {
            throw new BusinessException(400, "旧密码校验未通过，请重新输入");
        }
        if (request.getOldPassword().equals(request.getNewPassword())) {
            throw new BusinessException(400, "新密码不能与旧密码相同");
        }
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setMustChangePwd(0);
        sysUserMapper.updateById(user);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateProfile(UpdateProfileRequest request) {
        StpUtil.checkLogin();
        Long userId = StpUtil.getLoginIdAsLong();
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(401, "用户不存在");
        }
        if (request.getPhone() != null) {
            user.setPhone(StringUtils.hasText(request.getPhone()) ? request.getPhone().trim() : null);
        }
        if (request.getAvatarUrl() != null) {
            user.setAvatarUrl(StringUtils.hasText(request.getAvatarUrl()) ? request.getAvatarUrl().trim() : null);
        }
        sysUserMapper.updateById(user);
    }

    public void logout() {
        if (StpUtil.isLogin()) {
            StpUtil.logout();
        }
    }
}
