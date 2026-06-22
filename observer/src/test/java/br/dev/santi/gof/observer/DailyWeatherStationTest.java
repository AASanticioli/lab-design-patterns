package br.dev.santi.gof.observer;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

public class DailyWeatherStationTest {

    private WeatherStation station;
    private ObjectMapper mapper;
    private final Random random = new Random();

    @BeforeEach
    public void setUp() {
        station = new WeatherStation();
        mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
    }

    @AfterEach
    public void tearDown() {
        station.shutdown();
    }

    @Test
    public void testMultipleAreasWithRandomObservers() throws Exception {
        // 1. Load JSON from external file in resources/assets/
        InputStream jsonStream = getClass().getClassLoader().getResourceAsStream("assets/weather-data.json");
        assertNotNull(jsonStream, "JSON file not found in src/test/resources/assets/weather-data.json");

        // 2. Parse as List<DailyWeatherReport> (multiple areas)
        List<DailyWeatherReport> allReports = mapper.readValue(jsonStream, new TypeReference<List<DailyWeatherReport>>() {});

        System.out.printf("📂 [TEST] Loaded %d areas from external JSON file%n", allReports.size());

        // 3. Validate we have at least 2 areas
        assertTrue(allReports.size() >= 2, "JSON should contain at least 2 areas");

        // 4. Validate each area has 144 measurements (24h × 6 per hour)
        for (DailyWeatherReport report : allReports) {
            assertEquals(144, report.measurements().size(),
                    String.format("Area '%s' should have 144 measurements (24h at 10-min intervals)", report.area()));
        }

        // 5. Generate random number of observers (1 to 30) for resilience testing
        int numberOfObservers = random.nextInt(30) + 1;
        System.out.printf("🎲 [TEST] Starting resilience test with %d random observers...%n", numberOfObservers);

        // 6. Thread-safe collection to store results
        List<DailyWeatherReport> receivedReports = new CopyOnWriteArrayList<>();
        CountDownLatch latch = new CountDownLatch(numberOfObservers * allReports.size());

        // 7. Create and attach observers
        for (int i = 0; i < numberOfObservers; i++) {
            final int observerId = i + 1;
            Observer<DailyWeatherReport> testObserver = report -> {
                receivedReports.add(report);
                latch.countDown();
                System.out.printf("  ✅ Observer #%d processed %s%n", observerId, report.area());
            };
            station.attach(testObserver);
        }

        // 8. Dispatch all reports (multiple areas)
        long startTime = System.currentTimeMillis();
        for (DailyWeatherReport report : allReports) {
            station.setDailyReport(report);
        }
        long dispatchTime = System.currentTimeMillis() - startTime;

        System.out.printf("⚡ [Subject] Dispatched %d areas to %d observers in %d ms (non-blocking)%n",
                allReports.size(), numberOfObservers, dispatchTime);

        // 9. Wait for ALL observers to complete ALL reports
        boolean allCompleted = latch.await(10, TimeUnit.SECONDS);
        long totalTime = System.currentTimeMillis() - startTime;

        assertTrue(allCompleted,
                String.format("All observers should have processed all areas. Remaining: %d", latch.getCount()));

        // 10. Validate total received reports
        int expectedTotal = numberOfObservers * allReports.size();
        assertEquals(expectedTotal, receivedReports.size(),
                "All observers should have received all area reports");

        // 11. Validate data integrity for each area
        for (DailyWeatherReport expectedReport : allReports) {
            long countForArea = receivedReports.stream()
                    .filter(r -> r.area().equals(expectedReport.area()))
                    .count();

            assertEquals(numberOfObservers, countForArea,
                    String.format("All %d observers should have received data for %s",
                            numberOfObservers, expectedReport.area()));
        }

        System.out.printf("🏁 [TEST] Resilience test passed! %d observers × %d areas = %d total reports in %d ms%n",
                numberOfObservers, allReports.size(), expectedTotal, totalTime);
    }

    @Test
    public void testEmptyMeasurementsThrowsException() {
        DailyWeatherReport emptyReport = new DailyWeatherReport(
                -23.5, -46.6, "Test Area", Collections.emptyList()
        );

        assertThrows(IllegalArgumentException.class, () -> {
            station.setDailyReport(emptyReport);
        });
    }

    @Test
    public void testNullReportThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> {
            station.setDailyReport(null);
        });
    }
}