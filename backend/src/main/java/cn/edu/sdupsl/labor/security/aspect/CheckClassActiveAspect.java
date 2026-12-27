package cn.edu.sdupsl.labor.security.aspect;

import cn.edu.sdupsl.labor.common.enums.ClassLifecycleStatus;
import cn.edu.sdupsl.labor.common.enums.RoleType;
import cn.edu.sdupsl.labor.common.exception.ForbiddenException;
import cn.edu.sdupsl.labor.entity.SysClass;
import cn.edu.sdupsl.labor.entity.SysUser;
import cn.edu.sdupsl.labor.mapper.SysClassMapper;
import cn.edu.sdupsl.labor.mapper.SysUserMapper;
import cn.edu.sdupsl.labor.security.ClassScopeHelper;
import cn.edu.sdupsl.labor.security.annotation.CheckClassActive;
import cn.edu.sdupsl.labor.security.context.UserSessionContext;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Aspect
@Component
@Order(15)
public class CheckClassActiveAspect {

    private final ClassScopeHelper classScopeHelper;
    private final SysUserMapper sysUserMapper;
    private final SysClassMapper sysClassMapper;

    public CheckClassActiveAspect(
            ClassScopeHelper classScopeHelper,
            SysUserMapper sysUserMapper,
            SysClassMapper sysClassMapper) {
        this.classScopeHelper = classScopeHelper;
        this.sysUserMapper = sysUserMapper;
        this.sysClassMapper = sysClassMapper;
    }

    @Before("@annotation(checkClassActive)")
    public void checkActive(CheckClassActive checkClassActive) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        if (!RoleType.STUDENT.name().equals(ctx.getRoleType())) {
            return;
        }
        SysUser user = sysUserMapper.selectById(ctx.getUserId());
        Long classId = user != null ? user.getClassId() : ctx.getClassId();
        if (classId == null) {
            throw new ForbiddenException("学生账号未绑定有效行政班级，无法执行写操作");
        }
        SysClass sysClass = sysClassMapper.selectById(classId);
        if (sysClass == null || !Objects.equals(sysClass.getLifecycleStatus(), ClassLifecycleStatus.ACTIVE.getCode())) {
            throw new ForbiddenException(checkClassActive.message());
        }
    }
}
