package kz.crm.crm;

import org.springframework.web.bind.annotation.DeleteMapping;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/deals")
public class DealController {


    private final DealRepository repository;

    public DealController(DealRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Deal> all(@AuthenticationPrincipal CrmUserDetails me) {
        return repository.findAllByCompanyId(me.getCompanyId());
    }

    @GetMapping("/{id}")
    public Deal one(@PathVariable Long id, @AuthenticationPrincipal CrmUserDetails me) {
        return find(id, me);
    }

    @PatchMapping("/{id}/status")
    public Deal changeStatus(@PathVariable Long id, @RequestParam DealStatus status,
                             @AuthenticationPrincipal CrmUserDetails me) {
        Deal deal = find(id, me);
        deal.setStatus(status);
        return repository.save(deal);
    }

    @PatchMapping("/{id}/amount")
    public Deal changeAmount(@PathVariable Long id, @RequestParam BigDecimal amount,
                             @AuthenticationPrincipal CrmUserDetails me) {
        if (amount.signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Сумма не может быть отрицательной");
        }
        Deal deal = find(id, me);
        deal.setAmount(amount);
        return repository.save(deal);
    }
    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable Long id, @AuthenticationPrincipal CrmUserDetails me) {
        Deal deal = find(id, me);
        if (deal.getStatus() != DealStatus.NEW) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Удалить можно только неразобранную сделку");
        }
        repository.delete(deal);
        return Map.of("ok", true);
    }
    private Deal find(Long id, CrmUserDetails me) {
        return repository.findByIdAndCompanyId(id, me.getCompanyId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Сделка не найдена"));
    }
}