package kz.crm.crm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class InboxService {

    private static final Logger log = LoggerFactory.getLogger(InboxService.class);
    private static final String TELEGRAM_LABEL = "Telegram";

    private final ClientRepository clients;
    private final DealRepository deals;
    private final ConversationRepository conversations;
    private final MessageRepository messages;
    private final ChannelRepository channels;
    private final AppUserRepository users;
    private final TelegramApi telegram;
    private final TokenCipher cipher;

    public InboxService(ClientRepository clients, DealRepository deals, ConversationRepository conversations,
                        MessageRepository messages, ChannelRepository channels, AppUserRepository users,
                        TelegramApi telegram, TokenCipher cipher) {
        this.clients = clients;
        this.deals = deals;
        this.conversations = conversations;
        this.messages = messages;
        this.channels = channels;
        this.users = users;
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

        saveMessage(conversation, MessageDirection.IN, text, MessageKind.MESSAGE, null);
        return firstContact;
    }

    /** Записывает в переписку автоответ, который бот уже отправил клиенту. */
    @Transactional
    public void recordAutoReply(Channel channel, long chatId, String text) {
        Long companyId = channel.getCompany().getId();
        Client client = clients.findByCompanyIdAndTelegramChatId(companyId, chatId).orElse(null);
        if (client == null) {
            return;
        }
        Conversation conversation = conversations
                .findByClientIdAndChannelRefId(client.getId(), channel.getId()).orElse(null);
        if (conversation == null) {
            return;
        }
        saveMessage(conversation, MessageDirection.OUT, text, MessageKind.AUTO, null);
    }

    /** Ответ клиенту или внутренняя заметка. Заметка клиенту не уходит. */
    public Message sendReply(Long companyId, Long userId, Long conversationId, String body, boolean note) {
        Conversation conversation = conversations.findByIdAndCompanyId(conversationId, companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Диалог не найден"));
        AppUser author = users.getReferenceById(userId);

        if (note) {
            Message saved = saveMessage(conversation, MessageDirection.OUT, body, MessageKind.NOTE, author);
            log.info("Заметка в диалоге {}", conversationId);
            return saved;
        }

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
        Message saved = saveMessage(conversation, MessageDirection.OUT, body, MessageKind.MESSAGE, author);
        if (conversation.getAssignee() == null) {
            conversation.setAssignee(author);
            conversations.save(conversation);
        }
        log.info("Ответ клиенту в диалоге {}", conversationId);
        return saved;
    }

    /** Назначает ответственного. userId = null снимает назначение. */
    public Conversation assign(Long companyId, Long conversationId, Long userId) {
        Conversation conversation = conversations.findByIdAndCompanyId(conversationId, companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Диалог не найден"));
        if (userId == null) {
            conversation.setAssignee(null);
        } else {
            AppUser user = users.findByIdAndCompanyId(userId, companyId)
                    .filter(AppUser::isActive)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Сотрудник не найден"));
            conversation.setAssignee(user);
        }
        log.info("Диалог {}: ответственный {}", conversationId, userId);
        return conversations.save(conversation);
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

    private Message saveMessage(Conversation conversation, MessageDirection direction, String body,
                                MessageKind kind, AppUser author) {
        Message message = new Message();
        message.setConversation(conversation);
        message.setDirection(direction);
        message.setKind(kind);
        message.setAuthor(author);
        message.setBody(body);
        message.setCreatedAt(LocalDateTime.now());
        if (kind != MessageKind.NOTE) {
            conversation.setLastMessageAt(message.getCreatedAt());
            conversations.save(conversation);
        }
        return messages.save(message);
    }

    private String shorten(String text) {
        return text.length() <= 100 ? text : text.substring(0, 100) + "…";
    }
}