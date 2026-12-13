package kz.crm.crm;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Map;

@Component
public class TelegramApi {

    private final RestClient http = RestClient.create();

    @SuppressWarnings("unchecked")
    public Map<String, Object> getMe(String token) {
        Map<String, Object> result = (Map<String, Object>) call(token, "getMe", Map.of()).get("result");
        if (result == null) {
            throw new TelegramException(0, "Пустой ответ Telegram");
        }
        return result;
    }

    public void deleteWebhook(String token) {
        call(token, "deleteWebhook", Map.of("drop_pending_updates", false));
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getUpdates(String token, long offset) {
        List<Map<String, Object>> result =
                (List<Map<String, Object>>) call(token, "getUpdates", Map.of("offset", offset)).get("result");
        return result != null ? result : List.of();
    }

    public void sendMessage(String token, long chatId, String text) {
        call(token, "sendMessage", Map.of("chat_id", chatId, "text", text));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> call(String token, String method, Map<String, Object> params) {
        try {
            Map<String, Object> response = http.post()
                    .uri("https://api.telegram.org/bot" + token + "/" + method)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(params)
                    .retrieve()
                    .body(Map.class);
            if (response == null || !Boolean.TRUE.equals(response.get("ok"))) {
                throw new TelegramException(0, "Telegram вернул ошибку");
            }
            return response;
        } catch (RestClientResponseException e) {
            // Сообщения исходных ошибок содержат адрес с токеном, поэтому их не передаём
            throw new TelegramException(e.getStatusCode().value(), "Telegram ответил " + e.getStatusCode().value());
        } catch (RestClientException e) {
            throw new TelegramException(0, "Нет связи с Telegram");
        }
    }
}