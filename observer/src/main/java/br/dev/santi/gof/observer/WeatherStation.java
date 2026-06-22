package br.dev.santi.gof.observer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

public class WeatherStation implements Subject<DailyWeatherReport> {

    private static final Logger LOGGER = Logger.getLogger(WeatherStation.class.getName());

    private final List<Observer<DailyWeatherReport>> observers = new CopyOnWriteArrayList<>();
    private final ExecutorService executor = Executors.newFixedThreadPool(4);
    private DailyWeatherReport currentReport;

    @Override
    public void attach(Observer<DailyWeatherReport> observer) {
        if (observer == null) {
            throw new IllegalArgumentException("Observer cannot be null.");
        }
        observers.add(observer);
    }

    @Override
    public void detach(Observer<DailyWeatherReport> observer) {
        if (observer != null) {
            observers.remove(observer);
        }
    }

    @Override
    public void notifyObservers() {
        // FIX: Capture the current state to prevent race conditions during async execution.
        // If we used 'this.currentReport' directly inside the lambda, a subsequent
        // call to setDailyReport() could overwrite it before the executor runs the task.
        final DailyWeatherReport reportSnapshot = this.currentReport;

        for (Observer<DailyWeatherReport> observer : observers) {
            executor.submit(() -> {
                try {
                    // Now we use the immutable snapshot, not the mutable class field
                    observer.update(reportSnapshot);
                } catch (RuntimeException e) {
                    LOGGER.log(Level.SEVERE, "Critical failure in Observer: " + observer.getClass().getSimpleName(), e);
                    LOGGER.warning("Detaching faulty observer from notification list: " + observer.getClass().getSimpleName());
                    detach(observer); // Circuit breaker pattern
                } catch (Error e) {
                    LOGGER.log(Level.SEVERE, "Fatal JVM error detected in Observer", e);
                    throw e; // Propagate fatal errors
                }
            });
        }
    }

    public void setDailyReport(DailyWeatherReport report) {
        if (report == null || report.measurements() == null || report.measurements().isEmpty()) {
            throw new IllegalArgumentException("Report or measurements cannot be null/empty.");
        }
        this.currentReport = report;
        LOGGER.info("New state received. Dispatching notifications...");
        notifyObservers();
    }

    public void shutdown() {
        executor.shutdown();
    }
}