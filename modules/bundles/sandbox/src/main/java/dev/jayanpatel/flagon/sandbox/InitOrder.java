package dev.jayanpatel.flagon.sandbox;

// minecraft numbers entity data from the superclass's static initializer
final class InitOrder {
    static final StringBuilder LOG = new StringBuilder();

    private InitOrder() {
    }

    static class Parent {
        static {
            LOG.append("parent");
        }
    }

    static final class Child extends Parent {
        static final String ORDER;

        static {
            LOG.append(" child");
            ORDER = LOG.toString();
        }
    }
}
