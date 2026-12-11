package dev.jayanpatel.flagon.sandbox;

public class ReflectedByFactory {

    public static final String KIND = "factory";

    public static String create(String name) {
        return "parent " + name;
    }
}
