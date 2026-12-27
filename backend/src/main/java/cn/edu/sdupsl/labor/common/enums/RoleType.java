package cn.edu.sdupsl.labor.common.enums;

public enum RoleType {
    ADMIN("系统管理员"),
    TEACHER("任课教师"),
    STUDENT("学生");

    private final String label;

    RoleType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static boolean isValid(String value) {
        if (value == null) {
            return false;
        }
        for (RoleType r : values()) {
            if (r.name().equalsIgnoreCase(value)) {
                return true;
            }
        }
        return false;
    }
}
