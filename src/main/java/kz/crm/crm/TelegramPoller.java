package kz.crm.crm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class TelegramPoller {

    private static final Logger log = LoggerFactory.getLogger(TelegramPoller.class);

    private final TelegramApi telegram;
    private final InboxService inbox;
    private final ChannelRepository channels;
    private final TokenCipher cipher;
    private final Map<Long, Long> lastLogAt = new ConcurrentHashMap<>();

    public TelegramPoller(TelegramApi telegram, InboxService inbox, ChannelRepository channels, TokenCipher cipher) {
        this.telegram = telegram;
        this.inbox = inbox;
        this.channels = channels;
        this.cipher = cipher;
    }

    @Scheduled(fixedDelay = 2000)
    public void poll() {
        List<Channel> active;
        try {
            active = channels.findAllByTypeAndActiveTrue(ChannelService.TELEGRAM);
        } catch (Exception e) {
            logThrottled(0L, "Не удалось прочитать список каналов: " + e.getClass().getSimpleName());
            return;
        }
        for (Channel channel : active) {
            pollOne(channel);
        }
    }

    private void pollOne(Channel channel) {
        MDC.put("company", String.valueOf(channel.getCompany().getId()));
        try {
            String token = cipher.decrypt(channel.getTokenEncrypted());
            List<Map<String, Object>> updates = telegram.getUpdates(token, channel.getNextOffset());
            for (Map<String, Object> update : updates) {
                long updateId = ((Number) update.get("update_id")).longValue();
                MDC.put("requestId", "tg-" + channel.getId() + "-" + updateId);
                try {
                    handle(channel, token, update);
                } catch (Exception e) {
                    log.error("Не удалось обработать сообщение Telegram (канал {}, update {})",
                            channel.getId(), updateId, e);
                } finally {
                    MDC.remove("requestId");
                }
                channel.setNextOffset(updateId + 1);
                channels.save(channel);
            }
            markOk(channel);
        } catch (TelegramException e) {
            markError(channel, e);
        } catch (Exception e) {
            logThrottled(channel.getId(), "Сбой опроса канала " + channel.getId() + ": " + e.getClass().getSimpleName());
        } finally {
            MDC.remove("company");
        }
    }

    @SuppressWarnings("unchecked")
    private void handle(Channel channel, String token, Map<String, Object> update) {
        Map<String, Object> message = (Map<String, Object>) update.get("message");
        if (message == null || message.get("text") == null) {
            return;
        }
        Company company = channel.getCompany();
        String text = (String) message.get("text");
        Map<String, Object> chat = (Map<String, Object>) message.get("chat");
        long chatId = ((Number) chat.get("id")).longValue();

        if (text.startsWith("/start")) {
            telegram.sendMessage(token, chatId, "Здравствуйте! Вы написали в «" + company.getName()
                    + "». Напишите, что вам нужно, и мы свяжемся с вами.");
            return;
        }

        Map<String, Object> from = (Map<String, Object>) message.get("from");
        String name = from != null && from.get("first_name") != null
                ? (String) from.get("first_name")
                : "Telegram";

        boolean firstContact = inbox.receiveTelegram(channel, chatId, name, text);
        log.info("Telegram: сообщение принято, канал {}, чат {}, новый клиент: {}",
                channel.getId(), chatId, firstContact);
        if (firstContact) {
            String greeting = "Спасибо! Заявка принята, скоро свяжемся.";
            telegram.sendMessage(token, chatId, greeting);
            inbox.recordAutoReply(channel, chatId, greeting);
        }
    }

    private void markOk(Channel channel) {
        LocalDateTime now = LocalDateTime.now();
        if (channel.getLastError() != null || channel.getLastOkAt() == null
                || channel.getLastOkAt().isBefore(now.minusSeconds(60))) {
            channel.setLastOkAt(now);
            channel.setLastError(null);
            channels.save(channel);
        }
    }

    private void markError(Channel channel, TelegramException e) {
        String text;
        boolean deactivate = false;
        if (e.getStatus() == 401 || e.getStatus() == 404) {
            text = "Токен недействителен. Подключите бота заново.";
            deactivate = true;
        } else if (e.getStatus() == 409) {
            text = "Бот привязан к другой системе (вебхук). Подключите его заново.";
            deactivate = true;
        } else {
            text = "Нет связи с Telegram. Повторяем попытки.";
        }
        if (!text.equals(channel.getLastError())) {
            channel.setLastError(text);
            if (deactivate) {
                channel.setActive(false);
            }
            channels.save(channel);
            log.warn("Telegram, канал {}: {}", channel.getId(), text);
        }
    }

    private void logThrottled(Long key, String text) {
        long now = System.currentTimeMillis();
        Long last = lastLogAt.get(key);
        if (last == null || now - last > 60_000) {
            lastLogAt.put(key, now);
            log.warn(text);
        }
    }
}