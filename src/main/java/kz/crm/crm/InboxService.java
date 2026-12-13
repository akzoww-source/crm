package kz.crm.crm;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class InboxService {

    private static final String TELEGRAM_LABEL = "Telegram";

    private final ClientRepository clients;
    private final DealRepository deals;
    private final ConversationRepository conversations;
    private final MessageRepository messages;
    private final ChannelRepository channels;
    private final TelegramApi telegram;
    private final TokenCipher cipher;

    public InboxService(ClientRepository clients, DealRepository deals, ConversationRepository conversations,
                        MessageRepository messages, ChannelRepository channels,
                        TelegramApi telegram, TokenCipher cipher) {
        this.clients = clients;
        this.deals = deals;
        this.conversations = conversations;
        this.messages = messages;
        this.channels = channels;
        this.telegram = telegram;
        this.cipher = cipher;
    }

    /** Принимает сообщение клиента. Возвращает true, если он написал впервые. */
    @Transactional
    public boolean receiveTelegram(Channel channel, long chatId, String name, String text) {
        Company company = channel.getCompany();
        Client existing = clients.findByCompanyIdAndTelegramChatId(company.getId(), chatId).orElse(null);
        boolean firstContact = existing == null;
        Client client = firstContact ? createTelegramClient(company, chatId, name, text) : existing;

        Conversation conversation = conversations.findByClientIdAndChannelRefId(client.getId(), channel.getId())
                .orElseGet(() -> conversations.save(newConversation(company, client, channel)));

        saveMessage(conversation, MessageDirection.IN, text);
        return firstContact;
    }

    /** Отправляет ответ менеджера клиенту через бот этого диалога и сохраняет его в переписке. */
    public Message sendReply(Long companyId, Long conversationId, String body) {
        Conversation conversation = conversations.findByIdAndCompanyId(conversationId, companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Диалог не найден"));
        Long chatId = conversation.getClient().getTelegramChatId();
        if (chatId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "У клиента нет Telegram");
        }
        Channel channel = conversation.getChannelRef();
        if (channel == null) {
            channel = channels.findFirstByCompanyIdAndTypeAndActiveTrueOrderByIdAsc(companyId, ChannelService.TELEGRAM)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                            "Нет подключённого Telegram-бота"));
        }
        if (!channel.isActive()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Бот отключён. Подключите его в настройках.");
        }
        try {
            telegram.sendMessage(cipher.decrypt(channel.getTokenEncrypted()), chatId, body);
        } catch (TelegramException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Telegram не принял сообщение");
        }
        return saveMessage(conversation, MessageDirection.OUT, body);
    }

    private Client createTelegramClient(Company company, long chatId, String name, String text) {
        Client client = new Client();
        client.setCompany(company);
        client.setName(name);
        client.setSource(TELEGRAM_LABEL);
        client.setTelegramChatId(chatId);
        clients.save(client);

        Deal deal = new Deal();
        deal.setCompany(company);
        deal.setTitle(shorten(text));
        deal.setClient(client);
        deals.save(deal);
        return client;
    }

    private Conversation newConversation(Company company, Client client, Channel channel) {
        Conversation conversation = new Conversation();
        conversation.setCompany(company);
        conversation.setClient(client);
        conversation.setChannel(TELEGRAM_LABEL);
        conversation.setChannelRef(channel);
        return conversation;
    }

    private Message saveMessage(Conversation conversation, MessageDirection direction, String body) {
        Message message = new Message();
        message.setConversation(conversation);
        message.setDirection(direction);
        message.setBody(body);
        message.setCreatedAt(LocalDateTime.now());
        conversation.setLastMessageAt(message.getCreatedAt());
        conversations.save(conversation);
        return messages.save(message);
    }

    private String shorten(String text) {
        return text.length() <= 100 ? text : text.substring(0, 100) + "…";
    }
}