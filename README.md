# Java Design Patterns & Best Practices Workspace

[![Java](https://img.shields.io/badge/Java-17+-blue.svg)](https://adoptium.net/)
[![Gradle](https://img.shields.io/badge/Gradle-8.0+-02303A.svg)](https://gradle.org/)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

A multi-module workspace dedicated to exploring, implementing, and testing **GoF Design Patterns** and modern **Java Best Practices** (SOLID, Clean Code, Concurrency, Resilience).

---

## 📖 About

This repository serves as a comprehensive playground and reference for software architecture patterns. Each module focuses on a specific design pattern or architectural concept, providing production-ready implementations, rigorous unit tests, and detailed documentation.

Instead of simple "hello world" examples, this workspace emphasizes:
- **Thread-Safety & Concurrency**: Real-world async processing and race condition prevention.
- **Resilience**: Circuit breakers, fail-fast validation, and fault isolation.
- **Clean Code**: Strict adherence to SOLID principles, avoiding common anti-patterns.
- **Test-Driven Development**: Stress tests with randomized loads and external data fixtures.

---

## 📦 Modules

| Module | Description | Documentation |
| :--- | :--- | :--- |
| **[observer](./observer/)** | Production-grade implementation of the **Observer Pattern (GoF)** with async processing, generics, and resilience patterns. | [Read Observer README](./observer/README.md) |

*(More modules will be added as new patterns are explored)*

---

## 🏗️ Project Structure

```text
.
├── .gitignore
├── README.md                 # This file (Workspace Index)
└── observer/                 # Gradle Project / Module
    ├── README.md             # Detailed documentation for the Observer Pattern
    ├── build.gradle.kts      # Gradle build configuration (Kotlin DSL)
    ├── settings.gradle.kts   # Gradle settings
    ├── gradlew / gradlew.bat # Gradle Wrapper
    └── src/
        ├── main/java/        # Production source code
        └── test/             # Unit & Integration tests + JSON fixtures