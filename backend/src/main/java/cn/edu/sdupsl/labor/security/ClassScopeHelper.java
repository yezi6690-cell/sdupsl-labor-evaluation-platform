package cn.edu.sdupsl.labor.security;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpUtil;
import cn.edu.sdupsl.labor.common.enums.RoleType;
import cn.edu.sdupsl.labor.common.exception.BusinessException;
import cn.edu.sdupsl.labor.common.exception.ForbiddenException;
import cn.edu.sdupsl.labor.entity.RelTeacherClass;
import cn.edu.sdupsl.labor.entity.SysUser;
import cn.edu.sdupsl.labor.mapper.RelTeacherClassMapper;
import cn.edu.sdupsl.labor.mapper.SysUserMapper;
import cn.edu.sdupsl.labor.security.context.UserSessionContext;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Component
public class ClassScopeHelper {

    public static final String SESSION_USER_CTX_KEY = "USER_CTX";

    private final SysUserMapper sysUserMapper;
    private final RelTeacherClassMapper relTeacherClassMapper;

    public ClassScopeHelper(SysUserMapper sysUserMapper, RelTeacherClassMapper relTeacherClassMapper) {
        this.sysUserMapper = sysUserMapper;
        this.relTeacherClassMapper = relTeacherClassMapper;
    }

    /**
     * 构建用户会话上下文并写入 Sa-Token Session（持久化至 Redis）
     */
    public UserSessionContext buildAndCacheSessionContext(SysUser user) {
        UserSessionContext ctx = buildUserContext(user);
        SaSession session = StpUtil.getSessionByLoginId(user.getId());
        session.set(SESSION_USER_CTX_KEY, ctx);
        return ctx;
    }

    /**
     * 当管理员更新某教师班级绑定关系时，主动刷新该教师在线会话中的班级权限缓存
     */
    public void refreshTeacherSessionCache(Long teacherId) {
        if (teacherId == null) {
            return;
        }
        SaSession session = StpUtil.getSessionByLoginId(teacherId, false);
        if (session != null) {
            SysUser user = sysUserMapper.selectById(teacherId);
            if (user != null) {
                session.set(SESSION_USER_CTX_KEY, buildUserContext(user));
            }
        }
    }

    public UserSessionContext getCurrentUserContext() {
        StpUtil.checkLogin();
        Long loginId = StpUtil.getLoginIdAsLong();
        SaSession session = StpUtil.getSession();
        Object cached = session.get(SESSION_USER_CTX_KEY);
        if (cached instanceof UserSessionContext ctx) {
            return ctx;
        }
        SysUser user = sysUserMapper.selectById(loginId);
        if (user == null || !Objects.equals(user.getStatus(), 1)) {
            StpUtil.logout();
            throw new BusinessException(401, "用户状态异常，请重新登录");
        }
        return buildAndCacheSessionContext(user);
    }

    public List<Long> getTeacherAllowedClassIds(UserSessionContext ctx, String semesterCode) {
        if (ctx == null || !RoleType.TEACHER.name().equals(ctx.getRoleType())) {
            return Collections.emptyList();
        }
        if (StringUtils.hasText(semesterCode)) {
            Map<String, List<Long>> map = ctx.getSemesterClassMap();
            if (map == null) {
                return Collections.emptyList();
            }
            return map.getOrDefault(semesterCode.trim(), Collections.emptyList());
        }
        List<Long> all = ctx.getAllAllowedClassIds();
        return all != null ? all : Collections.emptyList();
    }

    public void assertCanAccessClass(UserSessionContext ctx, Long classId, String semesterCode) {
        if (classId == null) {
            return;
        }
        String role = ctx.getRoleType();
        if (RoleType.ADMIN.name().equals(role)) {
            return;
        }
        if (RoleType.TEACHER.name().equals(role)) {
            List<Long> allowed = getTeacherAllowedClassIds(ctx, semesterCode);
            if (!allowed.contains(classId)) {
                throw new ForbiddenException("无权访问非本人授课班级数据");
            }
            return;
        }
        if (RoleType.STUDENT.name().equals(role)) {
            if (!Objects.equals(ctx.getClassId(), classId)) {
                throw new ForbiddenException("无权访问非本人所属班级数据");
            }
            return;
        }
        throw new ForbiddenException("未知角色权限，拒绝访问");
    }

    public void assertCanAccessStudent(UserSessionContext ctx, Long studentId, String semesterCode) {
        if (studentId == null) {
            return;
        }
        String role = ctx.getRoleType();
        if (RoleType.ADMIN.name().equals(role)) {
            return;
        }
        if (RoleType.STUDENT.name().equals(role)) {
            if (!Objects.equals(ctx.getUserId(), studentId)) {
                throw new ForbiddenException("学生仅允许访问本人数据");
            }
            return;
        }
        if (RoleType.TEACHER.name().equals(role)) {
            SysUser target = sysUserMapper.selectById(studentId);
            if (target == null || !RoleType.STUDENT.name().equals(target.getRoleType())) {
                throw new BusinessException(404, "目标学生不存在");
            }
            List<Long> allowed = getTeacherAllowedClassIds(ctx, semesterCode);
            if (target.getClassId() == null || !allowed.contains(target.getClassId())) {
                throw new ForbiddenException("无权访问非本人授课班级数据");
            }
            return;
        }
        throw new ForbiddenException("未知角色权限，拒绝访问");
    }

    private UserSessionContext buildUserContext(SysUser user) {
        UserSessionContext ctx = new UserSessionContext();
        ctx.setUserId(user.getId());
        ctx.setUsername(user.getUsername());
        ctx.setRealName(user.getRealName());
        ctx.setRoleType(user.getRoleType());
        ctx.setDeptId(user.getDeptId());
        ctx.setClassId(user.getClassId());

        if (RoleType.TEACHER.name().equals(user.getRoleType())) {
            List<RelTeacherClass> bindings = relTeacherClassMapper.selectList(
                    new LambdaQueryWrapper<RelTeacherClass>()
                            .eq(RelTeacherClass::getTeacherId, user.getId())
                            .eq(RelTeacherClass::getIsActive, 1)
                            .orderByAsc(RelTeacherClass::getClassId)
            );
            Map<String, List<Long>> semMap = new HashMap<>();
            Set<Long> unionSet = new LinkedHashSet<>();
            for (RelTeacherClass rel : bindings) {
                semMap.computeIfAbsent(rel.getSemesterCode(), k -> new ArrayList<>());
                List<Long> list = semMap.get(rel.getSemesterCode());
                if (!list.contains(rel.getClassId())) {
                    list.add(rel.getClassId());
                }
                unionSet.add(rel.getClassId());
            }
            ctx.setSemesterClassMap(semMap);
            ctx.setAllAllowedClassIds(new ArrayList<>(unionSet));
        }
        return ctx;
    }
}
