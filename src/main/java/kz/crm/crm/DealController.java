package kz.crm.crm;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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
    public List<Deal> all() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public Deal one(@PathVariable Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Сделка не найдена"));
    }

    @PostMapping
    public Deal create(@Valid @RequestBody Deal deal) {
        return repository.save(deal);
    }

    @PatchMapping("/{id}/status")
    public Deal changeStatus(@PathVariable Long id, @RequestParam DealStatus status) {
        Deal deal = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Сделка не найдена"));
        deal.setStatus(status);
        return repository.save(deal);
    }

    @PatchMapping("/{id}/amount")
    public Deal changeAmount(@PathVariable Long id, @RequestParam BigDecimal amount) {
        if (amount.signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Сумма не может быть отрицательной");
        }
        Deal deal = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Сделка не найдена"));
        deal.setAmount(amount);
        return repository.save(deal);
    }
}