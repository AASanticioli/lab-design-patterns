package br.dev.santi.gof.observer;

import java.time.Instant;

public record WeatherMeasurement(Instant timestamp, float temperature, float humidity) {
}
