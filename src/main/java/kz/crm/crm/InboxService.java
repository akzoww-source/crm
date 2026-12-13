package kz.crm.crm;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class InboxService {

    private static final String TELEGRAM = "Telegram";

    private final ClientRepository clients;
    private final DealRepository deals;
    private final ConversationRepository conversations;
    private final MessageRepository messages;
    private final TelegramApi telegram;

    public InboxService(ClientRepository clients, DealRepository deals,
                        ConversationRepository conversations, MessageRepository messages,
                        TelegramApi telegram) {
        this.clients = clients;
        this.deals = deals;
        this.conversations = conversations;
        this.messages = messages;
        this.telegram = telegram;
    }

    /** Принимает сообщение клиента. Возвращает true, если он написал впервые. */
    @Transactional
    public boolean receiveTelegram(Company company, long chatId, String name, String text) {
        Client existing = clients.findByCompanyIdAndTelegramChatId(company.getId(), chatId).orElse(null);
        boolean firstContact = existing == null;
        Client client = firstContact ? createTelegramClient(company, chatId, name, text) : existing;

        Conversation conversation = conversations.findByClientIdAndChannel(client.getId(), TELEGRAM)
                .orElseGet(() -> conversations.save(newConversation(company, client)));

        saveMessage(conversation, MessageDirection.IN, text);
        return firstContact;
    }

    /** Отправляет ответ менеджера клиенту и сохраняет его в переписке. */
    public Message sendReply(Long companyId, Long conversationId, String body) {
        Conversation conversation = conversations.findByIdAndCompanyId(conversationId, companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Диалог не найден"));
        Long chatId = conversation.getClient().getTelegramChatId();
        if (chatId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "У клиента нет Telegram");
        }
        telegram.sendMessage(chatId, body);
        return saveMessage(conversation, MessageDirection.OUT, body);
    }

    private Client createTelegramClient(Company company, long chatId, String name, String text) {
        Client client = new Client();
        client.setCompany(company);
        client.setName(name);
        client.setSource(TELEGRAM);
        client.setTelegramChatId(chatId);
        clients.save(client);

        Deal deal = new Deal();
        deal.setCompany(company);
        deal.setTitle(shorten(text));
        deal.setClient(client);
        deals.save(deal);
        return client;
    }

    private Conversation newConversation(Company company, Client client) {
        Conversation conversation = new Conversation();
        conversation.setCompany(company);
        conversation.setClient(client);
        conversation.setChannel(TELEGRAM);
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