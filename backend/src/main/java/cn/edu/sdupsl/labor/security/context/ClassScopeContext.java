package cn.edu.sdupsl.labor.security.context;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class ClassScopeContext {

    private final Long userId;
    private final String roleType;
    private final Long studentClassId;
    private final Set<Long> allowedClassIds;

    public ClassScopeContext(Long userId, String roleType, Long studentClassId, List<Long> allowedClassIds) {
        this.userId = userId;
        this.roleType = roleType;
        this.studentClassId = studentClassId;
        if (allowedClassIds == null || allowedClassIds.isEmpty()) {
            this.allowedClassIds = Collections.emptySet();
        } else {
            this.allowedClassIds = Collections.unmodifiableSet(new LinkedHashSet<>(allowedClassIds));
        }
    }

    public Long getUserId() {
        return userId;
    }

    public String getRoleType() {
        return roleType;
    }

    public Long getStudentClassId() {
        return studentClassId;
    }

    public Set<Long> getAllowedClassIds() {
        return allowedClassIds;
    }
}
