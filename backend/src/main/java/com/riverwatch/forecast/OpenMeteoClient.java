package com.riverwatch.forecast;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.riverwatch.config.AppProperties;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** FR-021: hourly precipitation forecast from Open-Meteo (free, no API key). */
@Component
public class OpenMeteoClient {
    private static final Logger log = LoggerFactory.getLogger(OpenMeteoClient.class);
    public record Hourly(List<Instant> times, List<Double> precipitationMm) {}

    public static class ForecastUnavailableException extends Exception {
        public ForecastUnavailableException(String m) { super(m); }
    }

    private final AppProperties props;
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public OpenMeteoClient(AppProperties props) { this.props = props; }

    /** Tries twice (the second try after a short pause) before giving up. */
    public Hourly fetch(BigDecimal lat, BigDecimal lon) throws ForecastUnavailableException {
        ForecastUnavailableException last = null;
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                return fetchOnce(lat, lon);
            } catch (ForecastUnavailableException e) {
                last = e;
                try { Thread.sleep(1500); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); break; }
            }
        }
        log.warn("Open-Meteo request failed after retries: {}", last == null ? "unknown error" : last.getMessage());
        throw last;
    }

    private Hourly fetchOnce(BigDecimal lat, BigDecimal lon) throws ForecastUnavailableException {
        String url = props.getForecast().getApiBase() + "/v1/forecast?latitude=" + lat.toPlainString()
                + "&longitude=" + lon.toPlainString() + "&hourly=precipitation&forecast_days=3&timezone=UTC";
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15)).GET().build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) throw new ForecastUnavailableException("Forecast service returned " + res.statusCode());
            JsonNode hourly = mapper.readTree(res.body()).path("hourly");
            JsonNode t = hourly.path("time");
            JsonNode p = hourly.path("precipitation");
            if (!t.isArray() || !p.isArray() || t.size() == 0 || t.size() != p.size()) {
                throw new ForecastUnavailableException("Forecast service returned unexpected data");
            }
            List<Instant> times = new ArrayList<>();
            List<Double> mm = new ArrayList<>();
            for (int i = 0; i < t.size(); i++) {
                times.add(LocalDateTime.parse(t.get(i).asText()).toInstant(ZoneOffset.UTC));
                mm.add(p.get(i).isNull() ? null : p.get(i).asDouble());
            }
            return new Hourly(times, mm);
        } catch (IOException e) {
            throw new ForecastUnavailableException("Could not reach the forecast service");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ForecastUnavailableException("Forecast request was interrupted");
        } catch (RuntimeException e) {
            throw new ForecastUnavailableException("Forecast service returned unreadable data");
        }
    }
}
