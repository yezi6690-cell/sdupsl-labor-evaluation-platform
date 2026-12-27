package cn.edu.sdupsl.labor.common.enums;

public enum LaborType {
    DAILY("日常劳动"),
    SERVICE("服务劳动"),
    PRO("专业劳动");

    private final String label;

    LaborType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static boolean isValid(String val) {
        if (val == null) return false;
        for (LaborType t : values()) {
            if (t.name().equalsIgnoreCase(val)) return true;
        }
        return false;
    }

    public static String labelOf(String val) {
        if (val == null) return "未知分类";
        for (LaborType t : values()) {
            if (t.name().equalsIgnoreCase(val)) return t.label;
        }
        return val;
    }
}
