package java.util.concurrent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

class GreenPool implements ExecutorService {
    private final Deque<Runnable> queue = new ArrayDeque<>();
    private final List<Thread> workers = new ArrayList<>();
    private final int size;
    private final ThreadFactory factory;

    // termination waiters wait here, so a new task wakes only a worker
    private final Object terminated = new Object();

    private boolean shutdown;
    // workers waiting for a task
    private int idle;
    // idle workers woken but not yet running
    private int woken;
    private int busy;

    GreenPool(int size, ThreadFactory factory) {
        if (size <= 0) {
            throw new IllegalArgumentException("a pool needs at least one worker: " + size);
        }
        this.size = size;
        this.factory = factory;
    }

    @Override
    public void execute(Runnable task) {
        if (task == null) {
            throw new NullPointerException("task");
        }
        synchronized (this) {
            if (shutdown) {
                throw new RejectedExecutionException("this executor has been shut down");
            }
            queue.addLast(task);
            dispatch();
        }
    }

    // caller holds this
    private void dispatch() {
        if (idle > woken) {
            woken++;
            notify();
        } else if (workers.size() < size) {
            Thread worker = factory.newThread(this::work);
            worker.setDaemon(true);
            workers.add(worker);
            worker.start();
        }
    }

    private void work() {
        while (true) {
            Runnable task;
            synchronized (this) {
                try {
                    while (queue.isEmpty() && !shutdown) {
                        idle++;
                        try {
                            wait();
                        } finally {
                            idle--;
                            woken = Math.max(0, woken - 1);
                        }
                    }
                } catch (InterruptedException interrupted) {
                    leave();
                    return;
                }
                if (queue.isEmpty()) {
                    leave();
                    return;
                }
                task = queue.removeFirst();
                busy++;
            }
            try {
                task.run();
            } catch (RuntimeException | Error uncaught) {
                // a throwing task fails its future, not the worker
            } finally {
                boolean done;
                synchronized (this) {
                    busy--;
                    done = isTerminated();
                }
                if (done) {
                    signalTerminated();
                }
            }
        }
    }

    // caller holds this
    private void leave() {
        workers.remove(Thread.currentThread());
        if (!queue.isEmpty() && !shutdown) {
            dispatch();
        }
    }

    private void signalTerminated() {
        synchronized (terminated) {
            terminated.notifyAll();
        }
    }

    @Override
    public <T> Future<T> submit(Callable<T> task) {
        GreenFuture<T> future = new GreenFuture<>(task);
        execute(future::run);
        return future;
    }

    @Override
    public <T> Future<T> submit(Runnable task, T result) {
        return submit(() -> {
            task.run();
            return result;
        });
    }

    @Override
    public Future<?> submit(Runnable task) {
        return submit(task, null);
    }

    @Override
    public void shutdown() {
        synchronized (this) {
            shutdown = true;
            notifyAll();
        }
        signalTerminated();
    }

    @Override
    public List<Runnable> shutdownNow() {
        List<Runnable> abandoned;
        synchronized (this) {
            shutdown = true;
            abandoned = new ArrayList<>(queue);
            queue.clear();
            notifyAll();
        }
        signalTerminated();
        return abandoned;
    }

    @Override
    public synchronized boolean isShutdown() {
        return shutdown;
    }

    @Override
    public synchronized boolean isTerminated() {
        return shutdown && queue.isEmpty() && busy == 0;
    }

    @Override
    public boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException {
        long remaining = unit.toMillis(timeout);
        long deadline = System.currentTimeMillis() + remaining;
        synchronized (terminated) {
            while (!isTerminated() && remaining > 0L) {
                terminated.wait(remaining);
                remaining = deadline - System.currentTimeMillis();
            }
        }
        return isTerminated();
    }
}
