package kz.crm.crm;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
public class TelegramPoller {

    private final LeadService leadService;
    private final RestClient http = RestClient.create();
    private final String token;
    private long offset = 0;

    public TelegramPoller(LeadService leadService, @Value("${telegram.bot.token:}") String token) {
        this.leadService = leadService;
        this.token = token;
    }

    @SuppressWarnings("unchecked")
    @Scheduled(fixedDelay = 2000)
    public void poll() {
        if (token.isBlank()) {
            return;
        }
        try {
            Map<String, Object> response = http.get()
                    .uri(apiUrl("getUpdates") + "?offset=" + offset)
                    .retrieve()
                    .body(Map.class);
            List<Map<String, Object>> updates = (List<Map<String, Object>>) response.get("result");
            for (Map<String, Object> update : updates) {
                offset = ((Number) update.get("update_id")).longValue() + 1;
                handle(update);
            }
        } catch (Exception e) {
            // Текст ошибки не печатаем: в нём может оказаться адрес с токеном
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
        Number chatId = (Number) chat.get("id");

        if (text.startsWith("/start")) {
            reply(chatId, "Здравствуйте! Напишите, что вам нужно, и мы свяжемся с вами.");
            return;
        }

        Map<String, Object> from = (Map<String, Object>) message.get("from");
        String name = from != null && from.get("first_name") != null
                ? (String) from.get("first_name")
                : "Telegram";

        leadService.createLead(name, null, text, "Telegram");
        reply(chatId, "Спасибо! Заявка принята, скоро свяжемся.");
    }

    private void reply(Number chatId, String text) {
        http.post()
                .uri(apiUrl("sendMessage"))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("chat_id", chatId, "text", text))
                .retrieve()
                .toBodilessEntity();
    }

    private String apiUrl(String method) {
        return "https://api.telegram.org/bot" + token + "/" + method;
    }
}