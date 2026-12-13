package kz.crm.crm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
public class ChannelBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ChannelBootstrap.class);

    private final ChannelRepository channels;
    private final CompanyRepository companies;
    private final ChannelService service;
    private final ConversationRepository conversations;
    private final String envToken;

    public ChannelBootstrap(ChannelRepository channels, CompanyRepository companies, ChannelService service,
                            ConversationRepository conversations,
                            @Value("${telegram.bot.token:}") String envToken) {
        this.channels = channels;
        this.companies = companies;
        this.service = service;
        this.conversations = conversations;
        this.envToken = envToken;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (envToken.isBlank() || channels.count() > 0) {
            return;
        }
        Company company = companies.findFirstByOrderByIdAsc().orElse(null);
        if (company == null) {
            return;
        }
        try {
            Channel channel = service.connectTelegram(company, envToken);
            int attached = conversations.attachChannel(company.getId(), channel);
            log.info("Бот из TELEGRAM_BOT_TOKEN перенесён в базу: канал {}, диалогов привязано {}",
                    channel.getId(), attached);
        } catch (Exception e) {
            log.warn("Не удалось перенести бота из TELEGRAM_BOT_TOKEN: {}", e.getMessage());
        }
    }
}