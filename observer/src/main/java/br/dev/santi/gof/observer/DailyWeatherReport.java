package br.dev.santi.gof.observer;

import java.util.List;

public record DailyWeatherReport(
        double latitude,

        double longitude,

        String area,

        List<WeatherMeasurement> measurements
) {
}
