package cn.edu.sdupsl.labor.security.mybatis;

import cn.edu.sdupsl.labor.common.enums.RoleType;
import cn.edu.sdupsl.labor.security.context.ClassScopeContext;
import cn.edu.sdupsl.labor.security.context.ClassScopeContextHolder;
import com.baomidou.mybatisplus.extension.plugins.handler.MultiDataPermissionHandler;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Table;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * MyBatis-Plus 行级数据权限处理器：
 * 在 @TeacherClassScope 激活作用域内，对 sys_class / sys_user 及后续阶段业务表自动注入班级范围条件。
 */
@Component
public class TeacherClassDataPermissionHandler implements MultiDataPermissionHandler {

    @Override
    public Expression getSqlSegment(Table table, Expression where, String mappedStatementId) {
        ClassScopeContext ctx = ClassScopeContextHolder.get();
        if (ctx == null || table == null || table.getName() == null) {
            return null;
        }
        String role = ctx.getRoleType();
        if (RoleType.ADMIN.name().equals(role)) {
            return null;
        }

        String rawTable = table.getName().replace("`", "").toLowerCase(Locale.ROOT);
        String prefix = (table.getAlias() != null && table.getAlias().getName() != null)
                ? table.getAlias().getName() + "."
                : "";

        if (RoleType.TEACHER.name().equals(role)) {
            String classColumn = resolveTeacherClassColumn(rawTable);
            if (classColumn == null) {
                return null;
            }
            Set<Long> allowedIds = ctx.getAllowedClassIds();
            if (allowedIds == null || allowedIds.isEmpty()) {
                // 未绑定任何班级：必须安全返回空集合，绝不退化为查全表
                return parseExpr("1 = 0");
            }
            String joinedIds = allowedIds.stream()
                    .map(String::valueOf)
                    .collect(Collectors.joining(", "));
            return parseExpr(prefix + classColumn + " IN (" + joinedIds + ")");
        }

        if (RoleType.STUDENT.name().equals(role)) {
            if ("sys_user".equals(rawTable)) {
                return parseExpr(prefix + "id = " + ctx.getUserId());
            }
            if ("sys_class".equals(rawTable)) {
                if (ctx.getStudentClassId() == null) {
                    return parseExpr("1 = 0");
                }
                return parseExpr(prefix + "id = " + ctx.getStudentClassId());
            }
            if ("prac_daily_log".equals(rawTable)
                    || "eval_handbook".equals(rawTable)
                    || "eval_value_added".equals(rawTable)
                    || "act_internal_signup".equals(rawTable)
                    || "rep_annual_summary".equals(rawTable)) {
                return parseExpr(prefix + "student_id = " + ctx.getUserId());
            }
        }
        return null;
    }

    private String resolveTeacherClassColumn(String rawTable) {
        return switch (rawTable) {
            case "sys_class" -> "id";
            case "sys_user", "eval_handbook", "act_internal_signup", "prac_daily_log" -> "class_id";
            default -> null;
        };
    }

    private Expression parseExpr(String sqlCond) {
        try {
            return CCJSqlParserUtil.parseCondExpression(sqlCond);
        } catch (JSQLParserException e) {
            throw new IllegalStateException("Failed to build data permission SQL expression: " + sqlCond, e);
        }
    }
}
