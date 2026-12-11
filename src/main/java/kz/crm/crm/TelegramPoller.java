package kz.crm.crm;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class TelegramPoller {

    private final TelegramApi telegram;
    private final InboxService inbox;
    private long offset = 0;

    public TelegramPoller(TelegramApi telegram, InboxService inbox) {
        this.telegram = telegram;
        this.inbox = inbox;
    }

    @Scheduled(fixedDelay = 2000)
    public void poll() {
        if (!telegram.isEnabled()) {
            return;
        }
        try {
            for (Map<String, Object> update : telegram.getUpdates(offset)) {
                offset = ((Number) update.get("update_id")).longValue() + 1;
                handle(update);
            }
        } catch (Exception e) {
            System.out.println("Telegram: ошибка " + e.getClass().getSimpleName());
        }
    }

    @SuppressWarnings("unchecked")
    private void handle(Map<String, Object> update) {
        Map<String, Object> message = (Map<String, Object>) update.get("message");
        if (message == null || message.get("text") == null) {
            return;
        }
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

        boolean firstContact = inbox.receiveTelegram(chatId, name, text);
        if (firstContact) {
            telegram.sendMessage(chatId, "Спасибо! Заявка принята, скоро свяжемся.");
        }
    }
}