package cn.edu.sdupsl.labor.security.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 毕业归档期只读写保护注解：
 * 当学生所属班级 lifecycle_status != 1（如处于 2-毕业封存只读期 或 3-到期已清理）时，
 * 拦截所有学生端新增/修改/删除业务写请求。
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface CheckClassActive {

    String message() default "当前班级档案已毕业封存，仅支持只读查阅与下载";
}
