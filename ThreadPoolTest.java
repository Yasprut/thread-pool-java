import java.util.Set;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;


public class ThreadPoolTest {


    private static Set<Thread> runBatch(ThreadPool pool) throws InterruptedException {
        Set<Thread> threads = ConcurrentHashMap.newKeySet();

        CountDownLatch started = new CountDownLatch(3);
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch fourth = new CountDownLatch(1);


        // Все три потока будут заняты до вызова release.countDown().
        Runnable blockingTask = new Runnable() {
            @Override
            public void run() {
                threads.add(Thread.currentThread());
                started.countDown();

                try {
                    release.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        };


        Runnable fourthTask = new Runnable() {
            @Override
            public void run() {
                fourth.countDown();
            }
        };



        try {
            for (int i = 0; i < 3; i = i + 1) {
                pool.submit(blockingTask);
            }

            pool.submit(fourthTask);


            boolean allStarted = started.await(2, TimeUnit.SECONDS);
            if (!allStarted) {
                throw new AssertionError("Не все потоки запустились");
            }

            boolean fourthStarted = fourth.await(30, TimeUnit.MILLISECONDS);
            if (fourthStarted) {
                throw new AssertionError(
                        "Четвёртая задача началась, пока все потоки заняты");
            }
        } finally {
            release.countDown();
        }


        pool.awaitIdle();

        if (fourth.getCount() != 0) {
            throw new AssertionError("Не дождались четвёртой задачи");
        }

        return threads;
    }



    public static void main(String[] args) throws InterruptedException {
        ThreadPool pool = new ThreadPool(3);
        AtomicInteger done = new AtomicInteger();


        Runnable countTask = new Runnable() {
            @Override
            public void run() {
                done.incrementAndGet();
            }
        };


        try {
            Set<Thread> first = runBatch(pool);
            Set<Thread> second = runBatch(pool);

            if (!first.equals(second)) {
                throw new AssertionError("Во второй партии потоки поменялись");
            }


            // Здесь специально пропускаем awaitIdle(), чтобы проверить shutdown().
            for (int i = 0; i < 2000; i = i + 1) {
                pool.submit(countTask);
            }
        } finally {
            pool.shutdown();
        }


        if (done.get() != 2000) {
            throw new AssertionError("При остановке потерялись задачи");
        }


        try {
            pool.submit(countTask);
            throw new AssertionError("После остановки пул принял задачу");
        } catch (IllegalStateException expected) {
            System.out.println("Проверки пройдены");
        }
    }
}
