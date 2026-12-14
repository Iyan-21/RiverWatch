package com.riverwatch.forecast;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.riverwatch.config.AppProperties;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class OpenMeteoClientFailureTest {
    @Test
    void upstreamServerFailureIsReportedAsUnavailableAfterRetries() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/forecast", exchange -> {
            byte[] body = "upstream unavailable".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(503, body.length);
            try (var out = exchange.getResponseBody()) { out.write(body); }
        });
        server.start();
        try {
            AppProperties properties = new AppProperties();
            properties.getForecast().setApiBase("http://127.0.0.1:" + server.getAddress().getPort());
            OpenMeteoClient client = new OpenMeteoClient(properties);
            assertThrows(OpenMeteoClient.ForecastUnavailableException.class,
                    () -> client.fetch(new java.math.BigDecimal("10.3"), new java.math.BigDecimal("123.9")));
        } finally {
            server.stop(0);
        }
    }
}
