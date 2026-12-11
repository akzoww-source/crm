package kz.crm.crm;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Component
public class TelegramApi {

    private final RestClient http = RestClient.create();
    private final String token;

    public TelegramApi(@Value("${telegram.bot.token:}") String token) {
        this.token = token;
    }

    public boolean isEnabled() {
        return !token.isBlank();
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getUpdates(long offset) {
        try {
            Map<String, Object> response = http.get()
                    .uri(url("getUpdates") + "?offset=" + offset)
                    .retrieve()
                    .body(Map.class);
            return (List<Map<String, Object>>) response.get("result");
        } catch (RestClientException e) {
            // Текст исходной ошибки содержит адрес с токеном, поэтому не передаём его дальше
            throw new IllegalStateException("Telegram недоступен");
        }
    }

    public void sendMessage(long chatId, String text) {
        if (!isEnabled()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Telegram не настроен");
        }
        try {
            http.post()
                    .uri(url("sendMessage"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("chat_id", chatId, "text", text))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Telegram не принял сообщение");
        }
    }

    private String url(String method) {
        return "https://api.telegram.org/bot" + token + "/" + method;
    }
}