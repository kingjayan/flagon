package java.lang;

// one group; threads made with a group drop it
public class ThreadGroup {
    private final ThreadGroup parent;
    private final String name;

    public ThreadGroup(String name) {
        this(null, name);
    }

    public ThreadGroup(ThreadGroup parent, String name) {
        this.parent = parent;
        this.name = name;
    }

    public final String getName() {
        return name;
    }

    public final ThreadGroup getParent() {
        return parent;
    }

    public final int getMaxPriority() {
        return Thread.MAX_PRIORITY;
    }

    public int activeCount() {
        return Thread.activeCount();
    }

    public int activeGroupCount() {
        return 0;
    }

    public int enumerate(Thread[] list) {
        return enumerate(list, true);
    }

    public int enumerate(Thread[] list, boolean recurse) {
        if (list.length == 0) {
            return 0;
        }
        list[0] = Thread.currentThread();
        return 1;
    }

    public int enumerate(ThreadGroup[] list) {
        return 0;
    }

    public int enumerate(ThreadGroup[] list, boolean recurse) {
        return 0;
    }

    @Override
    public String toString() {
        return getClass().getName() + "[name=" + name + ",maxpri=" + getMaxPriority() + "]";
    }
}
