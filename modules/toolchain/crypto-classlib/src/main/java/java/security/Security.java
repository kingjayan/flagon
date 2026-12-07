package java.security;

import java.util.HashMap;
import java.util.Map;

// no providers: each algorithm class answers for itself
public final class Security {

    private static final Map<String, String> PROPERTIES = new HashMap<>();

    private Security() {
    }

    public static String getProperty(String key) {
        return PROPERTIES.get(key);
    }

    public static void setProperty(String key, String value) {
        PROPERTIES.put(key, value);
    }

    public static Provider getProvider(String name) {
        return null;
    }

    public static Provider[] getProviders() {
        return new Provider[0];
    }

    public static int addProvider(Provider provider) {
        return -1;
    }

    public static void removeProvider(String name) {
    }
}
