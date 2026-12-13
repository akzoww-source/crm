package kz.crm.crm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class TelegramPoller {

    private static final Logger log = LoggerFactory.getLogger(TelegramPoller.class);

    private final TelegramApi telegram;
    private final InboxService inbox;
    private final CompanyRepository companies;
    private long offset = 0;
    private long lastErrorLoggedAt = 0;

    public TelegramPoller(TelegramApi telegram, InboxService inbox, CompanyRepository companies) {
        this.telegram = telegram;
        this.inbox = inbox;
        this.companies = companies;
    }

    @Scheduled(fixedDelay = 2000)
    public void poll() {
        if (!telegram.isEnabled()) {
            return;
        }
        List<Map<String, Object>> updates;
        try {
            updates = telegram.getUpdates(offset);
        } catch (Exception e) {
            long now = System.currentTimeMillis();
            if (now - lastErrorLoggedAt > 60_000) {
                log.warn("Telegram: ошибка {}", e.getClass().getSimpleName());
                lastErrorLoggedAt = now;
            }
            return;
        }
        for (Map<String, Object> update : updates) {
            long updateId = ((Number) update.get("update_id")).longValue();
            offset = updateId + 1;
            MDC.put("requestId", "tg-" + updateId);
            try {
                handle(update);
            } catch (Exception e) {
                log.error("Не удалось обработать сообщение Telegram (update {})", updateId, e);
            } finally {
                MDC.remove("requestId");
                MDC.remove("company");
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void handle(Map<String, Object> update) {
        Map<String, Object> message = (Map<String, Object>) update.get("message");
        if (message == null || message.get("text") == null) {
            return;
        }
        Company company = companies.findFirstByOrderByIdAsc().orElse(null);
        if (company == null) {
            log.warn("Telegram: нет ни одной компании, сообщение пропущено");
            return;
        }
        MDC.put("company", String.valueOf(company.getId()));

        String text = (String) message.get("text");
        Map<String, Object> chat = (Map<String, Object>) message.get("chat");
        long chatId = ((Number) chat.get("id")).longValue();

        if (text.startsWith("/start")) {
            telegram.sendMessage(chatId, "Здравствуйте! Напишите, что вам нужно, и мы свяжемся с вами.");
            return;
        }

        Map<String, Object> from = (Map<String, Object>) message.get("from");
        String name = from != null && from.get("first_name") != null
                ? (String) from.get("first_name")
                : "Telegram";

        boolean firstContact = inbox.receiveTelegram(company, chatId, name, text);
        log.info("Telegram: сообщение принято, чат {}, новый клиент: {}", chatId, firstContact);
        if (firstContact) {
            telegram.sendMessage(chatId, "Спасибо! Заявка принята, скоро свяжемся.");
        }
    }
}