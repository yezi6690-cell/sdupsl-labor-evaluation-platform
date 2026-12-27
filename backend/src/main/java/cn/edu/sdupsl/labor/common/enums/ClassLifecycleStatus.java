package cn.edu.sdupsl.labor.common.enums;

public enum ClassLifecycleStatus {
    ACTIVE(1, "在校活跃期"),
    ARCHIVED_READONLY(2, "毕业封存只读期"),
    EXPIRED_CLEANED(3, "到期已清理");

    private final int code;
    private final String label;

    ClassLifecycleStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    public static String labelOf(Integer code) {
        if (code == null) {
            return "未知状态";
        }
        for (ClassLifecycleStatus s : values()) {
            if (s.code == code) {
                return s.label;
            }
        }
        return "未知状态";
    }
}
