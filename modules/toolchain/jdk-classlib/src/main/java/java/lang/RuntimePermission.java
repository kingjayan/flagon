package java.lang;

import java.security.Permission;

public final class RuntimePermission extends Permission {
    private final String actions;

    public RuntimePermission(String name) {
        this(name, null);
    }

    public RuntimePermission(String name, String actions) {
        super(name);
        this.actions = actions;
    }

    @Override
    public boolean implies(Permission other) {
        return other instanceof RuntimePermission && getName().equals(other.getName());
    }

    @Override
    public String getActions() {
        return "";
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RuntimePermission
                && getName().equals(((RuntimePermission) other).getName());
    }

    @Override
    public int hashCode() {
        return getName().hashCode();
    }
}
