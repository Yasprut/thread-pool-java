import java.util.ArrayDeque;

public final class ThreadPool {
    private static final int CAPACITY = 1024;


    private final ArrayDeque<Runnable> queue = new ArrayDeque<Runnable>(); // Очередь
    private final Thread[] workers;

    private int pending = 0;
    private boolean closed = false;



    public ThreadPool(int size) {
        if (size < 1) {
            throw new IllegalArgumentException("Нужен хотя бы один поток");
        }


        workers = new Thread[size];
        for (int i = 0; i < size; i = i + 1) {
            Runnable worker = new Runnable() {
                @Override
                public void run() {
                    work();
                }
            };

            workers[i] = new Thread(worker, "worker-" + i);
            workers[i].start();
        }
        // Создали воркеров каждому выделили тред, где он будет выполнять работу
    }



    public synchronized void submit(Runnable task) throws InterruptedException {
        if (task == null) {
            throw new NullPointerException();
        }

        while (queue.size() == CAPACITY && !closed) {
            wait();
        }
        if (closed) {
            throw new IllegalStateException("Пул уже закрыт");
        }

        queue.addLast(task);
        pending = pending + 1;

        if (queue.size() == 1) {
            notifyAll();
        }
    }



    private synchronized Runnable take() throws InterruptedException {
        while (queue.isEmpty() && !closed) {
            wait(); // Очередь пустая ждем
        }

        if (queue.size() == CAPACITY) {
            // В очереди освободится место.
            notifyAll();
        }
        return queue.pollFirst();
    }



    private void work() {
        while (true) {
            Runnable task;
            try {
                task = take();
            } catch (InterruptedException e) {
                // За остановку потоков отвечает shutdown.
                continue;
            }

            if (task == null) {
                return;
            }

            // Выполняем задачу без блокировки очереди.
            try {
                task.run();
            } catch (RuntimeException e) {
                e.printStackTrace();
            } finally {
                synchronized (this) {
                    pending = pending - 1;
                    if (pending == 0) {
                        notifyAll();
                    }
                }
            }
        }
    }


    public synchronized void awaitIdle() throws InterruptedException {
        while (pending > 0) {
            wait(); // Ждем пока все оставщиеся задачи завершаться 
        }
    }



    public void shutdown() throws InterruptedException {
        synchronized (this) {
            closed = true;
            notifyAll();
        }

        for (int i = 0; i < workers.length; i = i + 1) {
            workers[i].join(); // ждем завершения рабочих потоков
        }
    }
}
