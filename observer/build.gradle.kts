plugins {
    id("java")
}

group = "br.dev.santi"
version = "1.0-SNAPSHOT"

// Best practice: Use Java Toolchain to automatically provision the correct JDK version.
// This ensures the build uses JDK 17 even if the machine's default JDK is different.
java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

repositories {
    mavenCentral()
}

dependencies {
    // ==========================================
    // PRODUCTION DEPENDENCIES
    // ==========================================

    // Jackson for JSON parsing
    implementation("com.fasterxml.jackson.core:jackson-databind:2.22.0")

    // Jackson module for Java 8+ Date/Time support (required for Instant)
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.22.0")

    // ==========================================
    // TEST DEPENDENCIES
    // ==========================================

    // Using JUnit 5 BOM (Bill of Materials) for centralized version management.
    // Note: The IntelliJ template suggested "6.0.0", which is a placeholder/non-existent version.
    // Corrected to the latest stable JUnit 5 release (5.10.2).
    testImplementation(platform("org.junit:junit-bom:5.10.2"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()

    // Display test results and standard output (System.out.println) in the console
    testLogging {
        events("passed", "skipped", "failed")
        showStandardStreams = true
    }
}