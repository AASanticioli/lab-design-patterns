package br.dev.santi.gof.observer;

import java.util.Comparator;
import java.util.Random;

public class RandomObserver implements Observer<DailyWeatherReport> {

    private final String name;
    private final Random random = new Random();


    //===CONSTRUCTORS===================================================================================================
    public RandomObserver( String name) {
        this.name = name;
    }

    //===OBSERVER=======================================================================================================
    @Override
    public void update(DailyWeatherReport report) {
        final int RANDOM_BOUND = 1800;
        final int RANDOM_INCREMENT = 200;
        final float DEFAULT_MAX_TEMPERATURE = 0f;

        final int processingTimeMs = random.nextInt(RANDOM_BOUND) + RANDOM_INCREMENT;
        final String threadName = Thread.currentThread().getName();

        System.out.printf("  ⏳ [%s] %-20s started processing (estimated: %4d ms)%n", threadName, name + ":", processingTimeMs);

        try {
            Thread.sleep(processingTimeMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.printf("  ❌ [%s] %-20s was interrupted before completion.%n", threadName, name + ":");
            return;
        }

        float maxTemp = report.measurements().stream()
                .max(Comparator.comparing(WeatherMeasurement::temperature))
                .map(WeatherMeasurement::temperature)
                .orElse(DEFAULT_MAX_TEMPERATURE);

        System.out.printf("  ✅ [%s] %-20s completed! Processed %2d measurements for %s. Max Temp: %.1f°C%n",
                threadName,
                name + ":",
                report.measurements().size(),
                report.area(),
                maxTemp);
    }
}
