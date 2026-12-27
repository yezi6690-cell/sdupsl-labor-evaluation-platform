package cn.edu.sdupsl.labor.security.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 教师多班级行级数据隔离注解：
 * 1. ADMIN 放行全校数据；
 * 2. TEACHER 仅允许查询/操作本人绑定班级（allowed_class_ids），未绑定任何班级安全返回空集合，传入越权 classId/studentId 直接返回 403；
 * 3. STUDENT 仅允许访问本人数据。
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface TeacherClassScope {

    /**
     * 方法参数中表示班级ID的参数名（支持直接 Long 参数或请求体对象中的 classId 属性）
     */
    String classIdParam() default "";

    /**
     * 方法参数中表示学生用户ID的参数名（支持直接 Long 参数或请求体对象中的 studentId 属性）
     */
    String studentIdParam() default "";

    /**
     * 方法参数中表示学期编码的参数名（为空则校验该教师全部有效绑定班级）
     */
    String semesterParam() default "";

    /**
     * 是否同时开启 MyBatis-Plus 底层 SQL 行级自动过滤
     */
    boolean enforceSqlFilter() default true;
}
