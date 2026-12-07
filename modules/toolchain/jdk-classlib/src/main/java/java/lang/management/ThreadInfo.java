package java.lang.management;

public class ThreadInfo {
    private final Thread thread;

    ThreadInfo(Thread thread) {
        this.thread = thread;
    }

    public long getThreadId() {
        return thread.threadId();
    }

    public String getThreadName() {
        return thread.getName();
    }

    public Thread.State getThreadState() {
        return thread.getState();
    }

    public boolean isDaemon() {
        return thread.isDaemon();
    }

    public int getPriority() {
        return thread.getPriority();
    }

    public StackTraceElement[] getStackTrace() {
        return new StackTraceElement[0];
    }

    public LockInfo getLockInfo() {
        return null;
    }

    public String getLockName() {
        return null;
    }

    public long getLockOwnerId() {
        return -1;
    }

    public String getLockOwnerName() {
        return null;
    }

    public MonitorInfo[] getLockedMonitors() {
        return new MonitorInfo[0];
    }

    public LockInfo[] getLockedSynchronizers() {
        return new LockInfo[0];
    }

    public boolean isSuspended() {
        return false;
    }

    public boolean isInNative() {
        return false;
    }

    @Override
    public String toString() {
        return "\"" + getThreadName() + "\"" + (isDaemon() ? " daemon" : "") + " Id="
                + getThreadId() + " " + getThreadState() + "\n";
    }
}
