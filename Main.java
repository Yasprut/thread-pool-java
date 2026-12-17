import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.concurrent.atomic.AtomicIntegerArray;


public class Main {
    private static final int TASKS = 1000000;



    public static void main(String[] args) throws InterruptedException {
        int workers = 4;

        try {
            if (args.length > 0) {
                workers = Integer.parseInt(args[0]);
            }

            if (args.length > 1 || workers < 1) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException e) {
            System.err.println("Укажите одно положительное число потоков");
            System.exit(2);
            return;
        }


        AtomicIntegerArray hits = new AtomicIntegerArray(TASKS); // До: [0,  0,  0,  0,  0] после :[1, 1, 1, 1, 1] Задачи выполнены
        ThreadPool pool = new ThreadPool(workers);


        long start = System.nanoTime();
        long elapsed;

        try {
            for (int i = 0; i < TASKS; i = i + 1) {
                final int id = i;

                Runnable task = new Runnable() {
                    @Override
                    public void run() {
                        hits.incrementAndGet(id);
                    }
                };

                pool.submit(task); // Передаем задачу
            }


            pool.awaitIdle();
            elapsed = System.nanoTime() - start;
        } finally {
            pool.shutdown();
        }



        // У каждой задачи свой счётчик. Проверяем и пропуски, и повторы.
        for (int i = 0; i < TASKS; i = i + 1) {
            int count = hits.get(i);

            if (count != 1) {
                throw new IllegalStateException(
                        "Задача " + i + " выполнена " + count + " раз");
            }
        }


        System.out.println("Потоков: " + workers);
        System.out.println("Каждая из " + TASKS + " задач выполнена один раз.");
        System.out.println("Время: " + formatSeconds(elapsed) + " с");
    }



    private static String formatSeconds(long nanoseconds) {
        double seconds = nanoseconds / 1000000000.0;

        NumberFormat timeFormat = NumberFormat.getNumberInstance();
        timeFormat.setGroupingUsed(false);
        timeFormat.setMinimumFractionDigits(3);
        timeFormat.setMaximumFractionDigits(3);
        timeFormat.setRoundingMode(RoundingMode.HALF_UP);

        return timeFormat.format(seconds);
    }
}
