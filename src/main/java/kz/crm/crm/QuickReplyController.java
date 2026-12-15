package kz.crm.crm;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/quick-replies")
public class QuickReplyController {

    private final QuickReplyRepository replies;
    private final CompanyRepository companies;

    public QuickReplyController(QuickReplyRepository replies, CompanyRepository companies) {
        this.replies = replies;
        this.companies = companies;
    }

    @GetMapping
    public List<QuickReply> list(@AuthenticationPrincipal CrmUserDetails me) {
        return replies.findAllByCompanyIdOrderByTitleAsc(me.getCompanyId());
    }

    @PostMapping
    public QuickReply create(@Valid @RequestBody QuickReplyRequest request,
                             @AuthenticationPrincipal CrmUserDetails me) {
        Permissions.requireOwner(me);
        QuickReply reply = new QuickReply();
        reply.setCompany(companies.getReferenceById(me.getCompanyId()));
        reply.setTitle(request.title().trim());
        reply.setBody(request.body().trim());
        return replies.save(reply);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable Long id, @AuthenticationPrincipal CrmUserDetails me) {
        Permissions.requireOwner(me);
        QuickReply reply = replies.findByIdAndCompanyId(id, me.getCompanyId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Быстрый ответ не найден"));
        replies.delete(reply);
        return Map.of("ok", true);
    }
}