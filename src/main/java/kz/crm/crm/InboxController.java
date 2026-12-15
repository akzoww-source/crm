package kz.crm.crm;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/conversations")
public class InboxController {

    private final ConversationRepository conversations;
    private final MessageRepository messages;
    private final DealRepository deals;
    private final InboxService inbox;

    public InboxController(ConversationRepository conversations, MessageRepository messages,
                           DealRepository deals, InboxService inbox) {
        this.conversations = conversations;
        this.messages = messages;
        this.deals = deals;
        this.inbox = inbox;
    }

    @GetMapping
    public List<Conversation> list(@AuthenticationPrincipal CrmUserDetails me) {
        return conversations.findAllByCompanyIdOrderByLastMessageAtDesc(me.getCompanyId());
    }

    @GetMapping("/{id}")
    public Map<String, Object> one(@PathVariable Long id, @AuthenticationPrincipal CrmUserDetails me) {
        Conversation conversation = find(id, me);
        List<Deal> clientDeals = deals.findAllByCompanyIdAndClientIdOrderByIdDesc(
                me.getCompanyId(), conversation.getClient().getId());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("conversation", conversation);
        result.put("deals", clientDeals);
        return result;
    }

    @GetMapping("/{id}/messages")
    public List<Message> messages(@PathVariable Long id, @AuthenticationPrincipal CrmUserDetails me) {
        find(id, me);
        return messages.findByConversationIdOrderByCreatedAtAsc(id);
    }

    @PostMapping("/{id}/messages")
    public Message reply(@PathVariable Long id, @Valid @RequestBody ReplyRequest request,
                         @AuthenticationPrincipal CrmUserDetails me) {
        return inbox.sendReply(me.getCompanyId(), me.getId(), id, request.body(), Boolean.TRUE.equals(request.note()));
    }

    @PostMapping("/{id}/assignee")
    public Conversation assign(@PathVariable Long id, @RequestBody AssignRequest request,
                               @AuthenticationPrincipal CrmUserDetails me) {
        return inbox.assign(me.getCompanyId(), id, request.userId());
    }

    private Conversation find(Long id, CrmUserDetails me) {
        return conversations.findByIdAndCompanyId(id, me.getCompanyId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Диалог не найден"));
    }
}