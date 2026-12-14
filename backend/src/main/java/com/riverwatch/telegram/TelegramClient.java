package com.riverwatch.telegram;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.riverwatch.config.AppProperties;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Thin wrapper over the Telegram Bot API (FR-025 delivery channel). The token never appears in logs. */
@Component
public class TelegramClient {
    private static final Logger log = LoggerFactory.getLogger(TelegramClient.class);

    public record Update(long updateId, long chatId, String text) {}
    public record SendResult(boolean ok, boolean permanent, String error) {}

    private final AppProperties props;
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private volatile String botUsername;

    public TelegramClient(AppProperties props) { this.props = props; }

    public boolean enabled() { return props.getTelegram().enabled(); }

    private URI uri(String method) {
        return URI.create(props.getTelegram().getApiBase() + "/bot" + props.getTelegram().getBotToken() + "/" + method);
    }

    private JsonNode call(String method, Map<String, Object> body) throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder(uri(method)).timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body))).build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        JsonNode json = mapper.readTree(res.body());
        if (res.statusCode() >= 500) throw new IOException("Telegram server error " + res.statusCode());
        return json;
    }

    /** Bot username for the deep link; cached after the first success. Null when unavailable. */
    public String botUsername() {
        if (!enabled()) return null;
        if (botUsername != null) return botUsername;
        try {
            JsonNode r = call("getMe", Map.of());
            if (r.path("ok").asBoolean()) botUsername = r.path("result").path("username").asText(null);
        } catch (Exception e) {
            log.warn("Telegram getMe failed: {}", e.getClass().getSimpleName());
        }
        return botUsername;
    }

    public SendResult send(long chatId, String text) {
        if (!enabled()) return new SendResult(false, true, "Telegram is not configured");
        try {
            JsonNode r = call("sendMessage", Map.of("chat_id", chatId, "text", text));
            if (r.path("ok").asBoolean()) return new SendResult(true, false, null);
            int code = r.path("error_code").asInt();
            String desc = r.path("description").asText("Telegram refused the message");
            log.warn("Telegram sendMessage was rejected with status {}", code);
            // 400/403 (blocked the bot, chat not found) will never succeed on retry; 429 and others may.
            return new SendResult(false, code == 400 || code == 403, truncate(desc));
        } catch (Exception e) {
            log.warn("Telegram sendMessage failed: {}", e.getClass().getSimpleName());
            return new SendResult(false, false, truncate("Network error: " + e.getClass().getSimpleName()));
        }
    }

    /** Fetches new messages sent to the bot, starting after {@code offset}. */
    public List<Update> getUpdates(long offset) throws IOException, InterruptedException {
        JsonNode r = call("getUpdates", Map.of("offset", offset, "timeout", 0, "allowed_updates", List.of("message")));
        List<Update> out = new ArrayList<>();
        if (!r.path("ok").asBoolean()) return out;
        for (JsonNode u : r.path("result")) {
            JsonNode m = u.path("message");
            if (m.isMissingNode() || !"private".equals(m.path("chat").path("type").asText())) {
                out.add(new Update(u.path("update_id").asLong(), 0, null));
            } else {
                out.add(new Update(u.path("update_id").asLong(), m.path("chat").path("id").asLong(), m.path("text").asText(null)));
            }
        }
        return out;
    }

    private static String truncate(String s) { return s.length() > 250 ? s.substring(0, 250) : s; }
}
