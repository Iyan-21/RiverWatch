package com.riverwatch.telegram;

import com.riverwatch.household.HouseholdService;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** FR-018: polls the bot for "/start CODE" messages and links the sending chat to the matching household. */
@Component
public class TelegramLinkPoller {
    private static final Logger log = LoggerFactory.getLogger(TelegramLinkPoller.class);

    private final TelegramClient telegram;
    private final HouseholdService households;
    private final AtomicLong offset = new AtomicLong(0);

    public TelegramLinkPoller(TelegramClient telegram, HouseholdService households) {
        this.telegram = telegram;
        this.households = households;
    }

    @Scheduled(fixedDelay = 5000, initialDelay = 10000)
    public void poll() {
        if (!telegram.enabled()) return;
        try {
            for (TelegramClient.Update u : telegram.getUpdates(offset.get())) {
                offset.set(Math.max(offset.get(), u.updateId() + 1));
                if (u.chatId() == 0 || u.text() == null) continue;
                String t = u.text().trim();
                if (t.startsWith("/start")) {
                    String code = t.length() > 6 ? t.substring(6).trim() : "";
                    String name = code.isEmpty() ? null : households.completeLink(code, u.chatId());
                    if (name != null) {
                        telegram.send(u.chatId(), "RiverWatch Cebu: your household \"" + name
                                + "\" is now linked. You will receive rainfall and flood alerts here.");
                    } else {
                        telegram.send(u.chatId(), "That link code is invalid or has expired. Open the RiverWatch website, "
                                + "go to My Household and press \"Link Telegram\" to get a new one.");
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Telegram poll failed: {}", e.getClass().getSimpleName());
        }
    }
}
