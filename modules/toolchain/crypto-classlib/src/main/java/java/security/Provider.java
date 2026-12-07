package java.security;

import java.util.Properties;

public abstract class Provider extends Properties {

    private final String name;
    private final String info;
    private final String version;

    protected Provider(String name, String version, String info) {
        this.name = name;
        this.version = version;
        this.info = info;
    }

    public String getName() {
        return name;
    }

    public String getVersionStr() {
        return version;
    }

    public String getInfo() {
        return info;
    }

    @Override
    public String toString() {
        return name + " version " + version;
    }
}
