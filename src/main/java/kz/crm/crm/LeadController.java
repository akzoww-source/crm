package kz.crm.crm;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/leads")
public class LeadController {

    private final LeadService leadService;
    private final CompanyRepository companies;

    public LeadController(LeadService leadService, CompanyRepository companies) {
        this.leadService = leadService;
        this.companies = companies;
    }

    @GetMapping("/company")
    public Map<String, String> company(@RequestParam String key) {
        return Map.of("name", find(key).getName());
    }

    @PostMapping
    public Map<String, Object> receive(@Valid @RequestBody LeadRequest request) {
        Company company = find(request.companyKey());
        leadService.createLead(company, request.name().trim(), request.phone(), request.message(), "Сайт");
        return Map.of("ok", true);
    }

    private Company find(String key) {
        return companies.findByPublicKey(key)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Форма не найдена"));
    }
}