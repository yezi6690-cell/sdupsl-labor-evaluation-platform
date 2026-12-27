package cn.edu.sdupsl.labor.security.aspect;

import cn.edu.sdupsl.labor.security.ClassScopeHelper;
import cn.edu.sdupsl.labor.security.annotation.TeacherClassScope;
import cn.edu.sdupsl.labor.security.context.ClassScopeContext;
import cn.edu.sdupsl.labor.security.context.ClassScopeContextHolder;
import cn.edu.sdupsl.labor.security.context.UserSessionContext;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Aspect
@Component
@Order(10)
public class TeacherClassScopeAspect {

    private final ClassScopeHelper classScopeHelper;

    public TeacherClassScopeAspect(ClassScopeHelper classScopeHelper) {
        this.classScopeHelper = classScopeHelper;
    }

    @Around("@annotation(scope)")
    public Object enforceScope(ProceedingJoinPoint joinPoint, TeacherClassScope scope) throws Throwable {
        UserSessionContext userCtx = classScopeHelper.getCurrentUserContext();
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String[] paramNames = signature.getParameterNames();
        Object[] args = joinPoint.getArgs();

        String semesterCode = extractStringParam(paramNames, args, scope.semesterParam());
        Long classId = extractLongParam(paramNames, args, scope.classIdParam(), "classId");
        Long studentId = extractLongParam(paramNames, args, scope.studentIdParam(), "studentId");

        if (classId != null) {
            classScopeHelper.assertCanAccessClass(userCtx, classId, semesterCode);
        }
        if (studentId != null) {
            classScopeHelper.assertCanAccessStudent(userCtx, studentId, semesterCode);
        }

        List<Long> allowedClassIds = classScopeHelper.getTeacherAllowedClassIds(userCtx, semesterCode);
        ClassScopeContext prev = ClassScopeContextHolder.get();
        if (scope.enforceSqlFilter()) {
            ClassScopeContextHolder.set(new ClassScopeContext(
                    userCtx.getUserId(),
                    userCtx.getRoleType(),
                    userCtx.getClassId(),
                    allowedClassIds
            ));
        }
        try {
            return joinPoint.proceed();
        } finally {
            if (scope.enforceSqlFilter()) {
                if (prev != null) {
                    ClassScopeContextHolder.set(prev);
                } else {
                    ClassScopeContextHolder.clear();
                }
            }
        }
    }

    private String extractStringParam(String[] paramNames, Object[] args, String targetName) {
        if (!StringUtils.hasText(targetName) || paramNames == null || args == null) {
            return null;
        }
        for (int i = 0; i < paramNames.length; i++) {
            if (targetName.equals(paramNames[i]) && args[i] != null) {
                return String.valueOf(args[i]);
            }
        }
        return null;
    }

    private Long extractLongParam(String[] paramNames, Object[] args, String targetName, String fallbackProp) {
        if (!StringUtils.hasText(targetName) || paramNames == null || args == null) {
            return null;
        }
        for (int i = 0; i < paramNames.length; i++) {
            Object arg = args[i];
            if (arg == null) {
                continue;
            }
            if (targetName.equals(paramNames[i])) {
                Long direct = toLong(arg);
                if (direct != null) {
                    return direct;
                }
                BeanWrapperImpl bw = new BeanWrapperImpl(arg);
                if (bw.isReadableProperty(fallbackProp)) {
                    return toLong(bw.getPropertyValue(fallbackProp));
                }
            }
        }
        return null;
    }

    private Long toLong(Object val) {
        if (val instanceof Number num) {
            return num.longValue();
        }
        if (val instanceof String str && StringUtils.hasText(str)) {
            try {
                return Long.parseLong(str.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
