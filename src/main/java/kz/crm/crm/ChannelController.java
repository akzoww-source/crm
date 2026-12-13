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
@RequestMapping("/api/channels")
public class ChannelController {

    private final ChannelRepository channels;
    private final CompanyRepository companies;
    private final ChannelService service;

    public ChannelController(ChannelRepository channels, CompanyRepository companies, ChannelService service) {
        this.channels = channels;
        this.companies = companies;
        this.service = service;
    }

    @GetMapping
    public List<Map<String, Object>> list(@AuthenticationPrincipal CrmUserDetails me) {
        return channels.findAllByCompanyIdOrderByIdAsc(me.getCompanyId()).stream().map(this::view).toList();
    }

    @PostMapping
    public Map<String, Object> connect(@Valid @RequestBody ConnectChannelRequest request,
                                       @AuthenticationPrincipal CrmUserDetails me) {
        requireOwner(me);
        Company company = companies.findById(me.getCompanyId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Компания не найдена"));
        return view(service.connectTelegram(company, request.token()));
    }

    @PostMapping("/{id}/disable")
    public Map<String, Object> disable(@PathVariable Long id, @AuthenticationPrincipal CrmUserDetails me) {
        requireOwner(me);
        return view(service.disable(me.getCompanyId(), id));
    }

    private void requireOwner(CrmUserDetails me) {
        if (me.getRole() != Role.OWNER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Каналами управляет только владелец");
        }
    }

    private Map<String, Object> view(Channel channel) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", channel.getId());
        map.put("type", channel.getType());
        map.put("title", channel.getTitle());
        map.put("active", channel.isActive());
        map.put("lastOkAt", channel.getLastOkAt());
        map.put("lastError", channel.getLastError());
        return map;
    }
}