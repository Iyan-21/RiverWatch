package com.riverwatch.telegram;

import static org.junit.jupiter.api.Assertions.assertFalse;

import com.riverwatch.config.AppProperties;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class TelegramClientFailureTest {
    @Test
    void upstreamFailureReturnsFailedDeliveryInsteadOfCrashingTheCaller() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/bot", exchange -> {
            byte[] body = "{\"ok\":false,\"error_code\":500,\"description\":\"temporary outage\"}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(500, body.length);
            try (var out = exchange.getResponseBody()) { out.write(body); }
        });
        server.start();
        try {
            AppProperties properties = new AppProperties();
            properties.getTelegram().setApiBase("http://127.0.0.1:" + server.getAddress().getPort());
            properties.getTelegram().setBotToken("test-token");
            TelegramClient client = new TelegramClient(properties);
            TelegramClient.SendResult result = client.send(123L, "test message");
            assertFalse(result.ok());
            assertFalse(result.permanent());
        } finally {
            server.stop(0);
        }
    }
}
