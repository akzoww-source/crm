package kz.crm.crm;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/leads")
public class LeadController {

    private final ClientRepository clientRepository;
    private final DealRepository dealRepository;

    public LeadController(ClientRepository clientRepository, DealRepository dealRepository) {
        this.clientRepository = clientRepository;
        this.dealRepository = dealRepository;
    }

    @PostMapping
    public Deal receive(@Valid @RequestBody LeadRequest request) {
        Client client = new Client();
        client.setName(request.name());
        client.setPhone(request.phone());
        client.setSource(request.source() != null ? request.source() : "Сайт");
        clientRepository.save(client);

        Deal deal = new Deal();
        deal.setTitle(request.message() != null ? request.message() : "Новая заявка");
        deal.setClient(client);
        return dealRepository.save(deal);
    }
}