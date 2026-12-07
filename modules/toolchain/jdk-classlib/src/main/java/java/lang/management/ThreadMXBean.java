package java.lang.management;

public interface ThreadMXBean {
    ThreadInfo[] dumpAllThreads(boolean lockedMonitors, boolean lockedSynchronizers);

    boolean isObjectMonitorUsageSupported();

    boolean isSynchronizerUsageSupported();

    int getThreadCount();

    long[] getAllThreadIds();
}
