package kz.crm.crm;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final DealRepository dealRepository;
    private final ClientRepository clientRepository;

    public AnalyticsController(DealRepository dealRepository, ClientRepository clientRepository) {
        this.dealRepository = dealRepository;
        this.clientRepository = clientRepository;
    }

    @GetMapping
    public Map<String, Object> summary(@AuthenticationPrincipal CrmUserDetails me) {
        Long companyId = me.getCompanyId();
        List<Deal> deals = dealRepository.findAllByCompanyId(companyId);

        Map<String, Long> bySource = new LinkedHashMap<>();
        for (Deal deal : deals) {
            String source = deal.getClient().getSource() != null ? deal.getClient().getSource() : "Не указан";
            bySource.merge(source, 1L, Long::sum);
        }

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (DealStatus status : DealStatus.values()) {
            byStatus.put(status.name(), 0L);
        }
        for (Deal deal : deals) {
            byStatus.merge(deal.getStatus().name(), 1L, Long::sum);
        }

        BigDecimal revenue = BigDecimal.ZERO;
        for (Deal deal : deals) {
            boolean paid = deal.getStatus() == DealStatus.PAID || deal.getStatus() == DealStatus.CLOSED;
            if (paid && deal.getAmount() != null) {
                revenue = revenue.add(deal.getAmount());
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalClients", clientRepository.countByCompanyId(companyId));
        result.put("totalDeals", deals.size());
        result.put("bySource", bySource);
        result.put("byStatus", byStatus);
        result.put("revenue", revenue);
        return result;
    }
}