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

import java.util.List;

@RestController
@RequestMapping("/api/conversations")
public class InboxController {

    private final ConversationRepository conversations;
    private final MessageRepository messages;
    private final InboxService inbox;

    public InboxController(ConversationRepository conversations, MessageRepository messages, InboxService inbox) {
        this.conversations = conversations;
        this.messages = messages;
        this.inbox = inbox;
    }

    @GetMapping
    public List<Conversation> list(@AuthenticationPrincipal CrmUserDetails me) {
        return conversations.findAllByCompanyIdOrderByLastMessageAtDesc(me.getCompanyId());
    }

    @GetMapping("/{id}/messages")
    public List<Message> messages(@PathVariable Long id, @AuthenticationPrincipal CrmUserDetails me) {
        if (conversations.findByIdAndCompanyId(id, me.getCompanyId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Диалог не найден");
        }
        return messages.findByConversationIdOrderByCreatedAtAsc(id);
    }

    @PostMapping("/{id}/messages")
    public Message reply(@PathVariable Long id, @Valid @RequestBody ReplyRequest request,
                         @AuthenticationPrincipal CrmUserDetails me) {
        return inbox.sendReply(me.getCompanyId(), id, request.body());
    }
}