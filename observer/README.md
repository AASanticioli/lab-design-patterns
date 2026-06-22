# Weather Observer System

[![Java](https://img.shields.io/badge/Java-17-blue.svg)](https://adoptium.net/)
[![Gradle](https://img.shields.io/badge/Gradle-8.0+-02303A.svg)](https://gradle.org/)
[![JUnit](https://img.shields.io/badge/JUnit-5.10.2-green.svg)](https://junit.org/junit5/)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

A production-ready implementation of the **Observer Design Pattern** (GoF) for processing weather telemetry data in a distributed, asynchronous, and resilient manner.

## 📋 Overview

This project demonstrates how to build a scalable event-driven architecture using the Observer pattern, enhanced with modern Java features (Records, Generics, Concurrency API) and battle-tested resilience patterns (Circuit Breaker, Snapshot, Thread-Safe Collections).

The system simulates a weather station that collects temperature and humidity measurements every 10 minutes across multiple geographic areas and notifies an arbitrary number of observers (cache systems, databases, notification services) about daily batch reports.

---

## 🎯 The Observer Pattern (GoF)

### Theoretical Foundation

The **Observer Pattern** is a behavioral design pattern defined by the Gang of Four (GoF) in "Design Patterns: Elements of Reusable Object-Oriented Software". It establishes a **one-to-many dependency** between objects, so that when one object (the **Subject**) changes state, all its dependents (the **Observers**) are notified and updated automatically.

#### Key Participants

```
┌─────────────┐         ┌──────────────┐
│   Subject   │◄────────│   Observer   │
│  (Interface)│         │  (Interface) │
└──────┬──────┘         └──────┬───────┘
       │                       │
       │ attach(observer)      │ update(data)
       │ detach(observer)      │
       │ notifyObservers()     │
       │                       │
┌──────┴──────┐         ┌──────┴───────┐
│  Concrete   │         │  Concrete    │
│   Subject   │────────►│   Observer   │
│             │ notify  │              │
└─────────────┘         └──────────────┘
```

#### Core Principles

1. **Loose Coupling**: The Subject knows nothing about Concrete Observers, only that they implement the Observer interface
2. **Dynamic Relationships**: Observers can attach/detach at runtime without modifying the Subject
3. **Broadcast Communication**: The Subject doesn't need to know who its observers are or how many exist
4. **Open/Closed Principle**: New observers can be added without modifying existing code

### Implementation in This Project

Our implementation uses **Generics** to make the pattern type-safe and reusable:

```java
public interface Subject<T> {
    void attach(Observer<T> observer);
    void detach(Observer<T> observer);
    void notifyObservers();
}

public interface Observer<T> {
    void update(T data);
}
```

This allows us to have `WeatherStation` as a `Subject<DailyWeatherReport>` while other systems could use the same interfaces for `Subject<StockPrice>`, `Subject<UserActivity>`, etc.

---

## 🏗️ Implementation Details

### 1. Thread-Safety and Asynchronous Processing

The Subject uses an `ExecutorService` to dispatch notifications asynchronously, preventing slow observers from blocking the main thread:

```java
private final ExecutorService executor = Executors.newFixedThreadPool(4);

public void notifyObservers() {
    final DailyWeatherReport reportSnapshot = this.currentReport;
    
    for (Observer<DailyWeatherReport> observer : observers) {
        executor.submit(() -> observer.update(reportSnapshot));
    }
}
```

**Why a thread pool?**
- Reuses threads instead of creating new ones (expensive operation)
- Limits concurrent execution to prevent resource exhaustion
- Provides graceful shutdown capabilities

### 2. The Snapshot Pattern (Variable Capture)

One of the most critical fixes in this project was implementing **variable capture** to prevent race conditions:

```java
final DailyWeatherReport reportSnapshot = this.currentReport;

executor.submit(() -> observer.update(reportSnapshot));
```

**The Problem:**
Without the snapshot, if the Subject received two reports in quick succession (e.g., São Paulo then New York), observers for São Paulo might execute after the state was overwritten, receiving New York's data instead.

**The Solution:**
By capturing `this.currentReport` into a local `final` variable before submitting to the executor, we create an immutable snapshot that the lambda will reference, regardless of future state changes.

### 3. Circuit Breaker Pattern

The implementation includes automatic fault isolation:

```java
try {
    observer.update(reportSnapshot);
} catch (RuntimeException e) {
    LOGGER.severe("Critical failure in Observer");
    detach(observer); // Circuit breaker: remove faulty observer
}
```

This prevents a single buggy observer from:
- Continuously failing and consuming thread pool resources
- Generating endless error logs
- Potentially causing cascading failures

### 4. Thread-Safe Collections

We use `CopyOnWriteArrayList` for the observer registry:

```java
private final List<Observer<DailyWeatherReport>> observers = new CopyOnWriteArrayList<>();
```

This allows safe iteration during `notifyObservers()` even if an observer calls `attach()` or `detach()` during its `update()` execution, preventing `ConcurrentModificationException`.

---

## 🎨 Other Patterns Used

### Strategy Pattern (Implicit)

The generic interfaces allow different processing strategies:

```java
Observer<DailyWeatherReport> cacheUpdater = new RandomProcessingObserver("CacheUpdater");
Observer<DailyWeatherReport> emailNotifier = new RandomProcessingObserver("EmailNotifier");
Observer<DailyWeatherReport> analyticsDb = new RandomProcessingObserver("AnalyticsDB");
```

Each observer implements its own strategy for processing weather data without the Subject knowing the details.

### DTO Pattern with Records

We use Java Records for immutable, thread-safe data transfer:

```java
public record WeatherMeasurement(
    Instant timestamp, 
    float temperature, 
    float humidity
) {}

public record DailyWeatherReport(
    double latitude,
    double longitude,
    String area,
    List<WeatherMeasurement> measurements
) {}
```

**Benefits:**
- Immutable by default (thread-safe)
- Auto-generated `equals()`, `hashCode()`, `toString()`
- Compact syntax
- Cannot be modified after creation

### Fail-Fast Validation

All public methods validate inputs immediately:

```java
public void setDailyReport(DailyWeatherReport report) {
    if (report == null || report.measurements() == null || report.measurements().isEmpty()) {
        throw new IllegalArgumentException("Report or measurements cannot be null/empty.");
    }
    // ... rest of implementation
}
```

This prevents invalid state from propagating through the system.

---

## 🧪 Test Philosophy

### Why Random Number of Observers (1-30)?

```java
int numberOfObservers = random.nextInt(30) + 1;
```

**Resilience Testing:**
- **Scalability Validation**: Proves the system handles varying loads without performance degradation
- **Concurrency Stress Test**: Validates thread-safety under different levels of contention
- **Real-World Simulation**: In production, the number of observers varies dynamically based on traffic
- **No False Positives**: If the code has race conditions, random testing will eventually expose them

### Why Multiple Geographic Areas?

The test loads data for São Paulo and New York simultaneously:

**Integration Testing:**
- Validates that observers correctly process data from different sources
- Tests the system's ability to handle multiple concurrent streams
- Ensures no cross-contamination between different areas' data
- Simulates a global monitoring system

### Why External JSON File?

```
src/test/resources/assets/weather-data.json
```

**Separation of Concerns:**
- **Data Independence**: Test data can be modified without recompiling
- **Realistic Scenarios**: Uses actual weather patterns (144 measurements per area = 24h at 10-min intervals)
- **Maintainability**: QA teams can update test scenarios without touching code
- **Version Control**: Data changes are tracked separately from logic changes

### Why CountDownLatch and AtomicReference?

```java
CountDownLatch latch = new CountDownLatch(numberOfObservers * allReports.size());
List<DailyWeatherReport> receivedReports = new CopyOnWriteArrayList<>();
```

**Proper Async Testing:**
- **No Arbitrary Sleeps**: `Thread.sleep()` in tests is fragile and slow
- **Deterministic Synchronization**: Test waits exactly until all observers complete
- **Thread-Safe Collection**: `CopyOnWriteArrayList` prevents race conditions during result collection
- **Timeout Protection**: `latch.await(10, TimeUnit.SECONDS)` prevents hanging tests

### Race Condition Testing

The test intentionally dispatches reports in quick succession:

```java
for (DailyWeatherReport report : allReports) {
    station.setDailyReport(report); // São Paulo, then New York milliseconds later
}
```

**What This Proves:**
- The **Snapshot Pattern** correctly isolates state
- Each observer receives the correct data for each area
- No observer receives mixed or corrupted data
- The system is truly asynchronous and non-blocking

---

## 📁 Project Structure

```
weather-observer-system/
├── build.gradle.kts              # Gradle build configuration (Kotlin DSL)
├── README.md                     # This file
├── src/
│   ├── main/
│   │   └── java/
│   │       ├── Subject.java                      # Observer Pattern Interface
│   │       ├── Observer.java                     # Observer Pattern Interface
│   │       ├── WeatherMeasurement.java           # Immutable DTO
│   │       ├── DailyWeatherReport.java           # Immutable DTO
│   │       ├── WeatherStation.java               # Concrete Subject
│   │       ├── RandomProcessingObserver.java     # Concrete Observer
│   │       └── ObserverPatternBatchDemo.java     # Demo Application
│   └── test/
│       ├── java/
│       │   └── DailyWeatherStationTest.java      # Comprehensive Tests
│       └── resources/
│           └── assets/
│               └── weather-data.json             # Test Data (2 areas, 144 measurements each)
```

---

## 🚀 How to Run

### Prerequisites
- Java 17 or higher
- Gradle 8.0+ (or use the Gradle Wrapper)

### Build and Test

```bash
# Compile the project
./gradlew build

# Run tests with detailed output
./gradlew test --info

# Run only tests
./gradlew test
```

### Run the Demo Application

```bash
./gradlew run
```

Or compile and run directly:

```bash
./gradlew build
java -jar build/libs/weather-observer-system-1.0-SNAPSHOT.jar
```

### Expected Test Output

```
📂 [TEST] Loaded 2 areas from external JSON file
🎲 [TEST] Starting resilience test with 23 random observers...
  ✅ Observer #5 processed Sao Paulo, SP, Brazil
  ✅ Observer #12 processed New York, NY, USA
  ✅ Observer #3 processed Sao Paulo, SP, Brazil
  ...
⚡ [Subject] Dispatched 2 areas to 23 observers in 12 ms (non-blocking)
🏁 [TEST] Resilience test passed! 23 observers × 2 areas = 46 total reports in 1847 ms
```

---

## 🛠️ Technologies

| Technology | Purpose | Version |
|------------|---------|---------|
| Java | Programming Language | 17 |
| Gradle | Build Tool | 8.0+ |
| JUnit 5 | Testing Framework | 5.10.2 |
| Jackson | JSON Processing | 2.15.2 |
| Java Concurrency API | Thread Management | Built-in |

---

## 📚 Design Decisions

### Why Not Use `java.util.Observable`?

The legacy `java.util.Observable` and `java.util.Observer` classes were deprecated in Java 9 and removed in Java 11 due to:
- Poor design (Observable is a class, not an interface, limiting inheritance)
- Thread-safety issues
- Tight coupling

Our custom implementation provides better flexibility and follows modern best practices.

### Why Generics Instead of Specific Types?

Using `Subject<T>` and `Observer<T>` makes the pattern reusable across different domains:
- Weather monitoring
- Stock price tracking
- User activity logging
- IoT sensor networks

### Why Asynchronous Instead of Synchronous?

**Synchronous (GoF Original):**
- Simple to understand
- Easy to debug
- Predictable execution order

**Asynchronous (Our Implementation):**
- Non-blocking (main thread never waits)
- Better scalability (slow observers don't block others)
- Real-world ready (I/O operations, network calls)
- Production-grade resilience

---

## 🔍 Common Pitfalls and How We Avoided Them

### 1. Side Effects in Constructors

**❌ Anti-Pattern:**
```java
public RandomProcessingObserver(String name, Subject subject) {
    this.name = name;
    subject.attach(this); // Side effect!
}
```

**✅ Our Approach:**
```java
public RandomProcessingObserver(String name) {
    this.name = name; // Pure initialization
}

// Explicit wiring in client code
station.attach(observer);
```

### 2. Generic Exception Handling

**❌ Anti-Pattern:**
```java
catch (Exception e) {
    // Swallows all exceptions, hides bugs
}
```

**✅ Our Approach:**
```java
catch (RuntimeException e) {
    LOGGER.severe("Critical failure", e);
    detach(observer); // Circuit breaker
}
catch (Error e) {
    LOGGER.severe("Fatal JVM error", e);
    throw e; // Propagate fatal errors
}
```

### 3. Mixing Logging Mechanisms

**❌ Anti-Pattern:**
```java
System.out.println("Info message");
LOGGER.info("Another message");
```

**✅ Our Approach:**
```java
LOGGER.info(() -> "Consistent logging");
LOGGER.fine(() -> "Debug details");
LOGGER.warning(() -> "Warnings");
```

---

## 🎓 Learning Outcomes

By studying this project, you'll understand:

1. **How to implement the Observer Pattern** following GoF principles
2. **Thread-safety in event-driven systems** using modern Java concurrency
3. **Resilience patterns** (Circuit Breaker, Snapshot, Fail-Fast)
4. **Test-driven development** for asynchronous code
5. **Clean Code principles** (SRP, OCP, DIP)
6. **Production-ready logging** strategies
7. **Immutable data structures** with Java Records
8. **Generic programming** for reusable patterns

---

## 📖 References

- Gamma, E., Helm, R., Johnson, R., & Vlissides, J. (1994). *Design Patterns: Elements of Reusable Object-Oriented Software*. Addison-Wesley.
- [Java Concurrency in Practice](https://jcip.net/) by Brian Goetz
- [Clean Code](https://www.oreilly.com/library/view/clean-code-a/9780136083238/) by Robert C. Martin
- [Effective Java](https://www.oreilly.com/library/view/effective-java/9780134686097/) by Joshua Bloch

---

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

---

**Built with ❤️ using Java 17 and modern design patterns.**