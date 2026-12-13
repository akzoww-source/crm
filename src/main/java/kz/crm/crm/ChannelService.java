package kz.crm.crm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@Service
public class ChannelService {

    public static final String TELEGRAM = "TELEGRAM";

    private static final Logger log = LoggerFactory.getLogger(ChannelService.class);

    private final ChannelRepository channels;
    private final TelegramApi telegram;
    private final TokenCipher cipher;

    public ChannelService(ChannelRepository channels, TelegramApi telegram, TokenCipher cipher) {
        this.channels = channels;
        this.telegram = telegram;
        this.cipher = cipher;
    }

    public Channel connectTelegram(Company company, String token) {
        String clean = token.trim();

        Map<String, Object> me;
        try {
            me = telegram.getMe(clean);
        } catch (TelegramException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Токен не подошёл. Проверьте, что скопировали его из @BotFather целиком.");
        }
        String botId = String.valueOf(((Number) me.get("id")).longValue());
        String title = me.get("username") != null ? "@" + me.get("username") : "Telegram-бот";

        try {
            telegram.deleteWebhook(clean);
        } catch (TelegramException e) {
            log.warn("Не удалось снять вебхук у бота {}", botId);
        }

        Channel channel = channels.findByTypeAndExternalId(TELEGRAM, botId).orElse(null);
        if (channel != null && !channel.getCompany().getId().equals(company.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Этот бот уже подключён другой компанией.");
        }
        if (channel == null) {
            channel = new Channel();
            channel.setCompany(company);
            channel.setType(TELEGRAM);
            channel.setExternalId(botId);
        }
        channel.setTitle(title);
        channel.setTokenEncrypted(cipher.encrypt(clean));
        channel.setActive(true);
        channel.setLastError(null);

        try {
            Channel saved = channels.save(channel);
            log.info("Подключён Telegram-бот: канал {}, компания {}", saved.getId(), company.getId());
            return saved;
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Этот бот уже подключён.");
        }
    }

    public Channel disable(Long companyId, Long channelId) {
        Channel channel = channels.findByIdAndCompanyId(channelId, companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Канал не найден"));
        channel.setActive(false);
        channels.save(channel);
        log.info("Канал {} отключён, компания {}", channelId, companyId);
        return channel;
    }
}