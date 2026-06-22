package br.dev.santi;

import br.dev.santi.gof.observer.*;

public class Main {
    static void main()  throws InterruptedException {
        WeatherStation station = new WeatherStation();

        // Clean instantiation (no side effects)
        Observer<DailyWeatherReport> cacheUpdater = new RandomObserver("Observer_01");
        Observer<DailyWeatherReport> emailNotifier = new RandomObserver("Observer_02");
        Observer<DailyWeatherReport> analyticsDb = new RandomObserver("Observer_03");

        // Explicit wiring (Client responsibility)
        station.attach(cacheUpdater);
        station.attach(emailNotifier);
        station.attach(analyticsDb);

        System.out.println("=== CYCLE 1: All observers active ===");

        // Simulating a daily batch report
        DailyWeatherReport mockReport = new DailyWeatherReport(
                -23.5505,
                -46.6333,
                "Sao Paulo, BR",
                java.util.List.of(
                        new WeatherMeasurement(java.time.Instant.parse("2023-10-27T00:00:00Z"), 19.2f, 82.0f),
                        new WeatherMeasurement(java.time.Instant.parse("2023-10-27T12:00:00Z"), 28.5f, 55.0f)
                )
        );

        station.setDailyReport(mockReport);
        System.out.println("  🚀 [Main Thread] Subject released immediately after notify().\n");

        // Wait for async threads to finish
        Thread.sleep(2500);

        System.out.println("\n=== CYCLE 2: Detaching EmailNotifier ===");
        station.detach(emailNotifier);
        station.setDailyReport(mockReport);
        System.out.println("  🚀 [Main Thread] Subject released again.\n");

        Thread.sleep(2500);

        station.shutdown();
        System.out.println("\n🏁 System shut down gracefully.");
    }
}
