package kz.crm.crm;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LeadService {

    private final ClientRepository clientRepository;
    private final DealRepository dealRepository;

    public LeadService(ClientRepository clientRepository, DealRepository dealRepository) {
        this.clientRepository = clientRepository;
        this.dealRepository = dealRepository;
    }

    @Transactional
    public Deal createLead(Company company, String name, String phone, String message, String source) {
        Client client = new Client();
        client.setCompany(company);
        client.setName(name);
        client.setPhone(phone);
        client.setSource(source != null ? source : "Сайт");
        clientRepository.save(client);

        String title = message != null && !message.isBlank() ? message.trim() : "Новая заявка";
        Deal deal = new Deal();
        deal.setCompany(company);
        deal.setTitle(title.length() <= 200 ? title : title.substring(0, 200));
        deal.setClient(client);
        return dealRepository.save(deal);
    }
}