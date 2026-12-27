package cn.edu.sdupsl.labor.security.context;

public final class ClassScopeContextHolder {

    private static final ThreadLocal<ClassScopeContext> HOLDER = new ThreadLocal<>();

    private ClassScopeContextHolder() {
    }

    public static void set(ClassScopeContext context) {
        HOLDER.set(context);
    }

    public static ClassScopeContext get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
