package javax.security.auth.x500;

import java.io.Serializable;
import java.security.Principal;

public final class X500Principal implements Principal, Serializable {

    public static final String RFC2253 = "RFC2253";

    private final String name;

    public X500Principal(String name) {
        this.name = name;
    }

    @Override
    public String getName() {
        return name;
    }

    public String getName(String format) {
        return name;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof X500Principal that && name.equalsIgnoreCase(that.name);
    }

    @Override
    public int hashCode() {
        return name.toLowerCase().hashCode();
    }

    @Override
    public String toString() {
        return name;
    }
}
