package kz.crm.crm;

import org.springframework.stereotype.Service;

@Service
public class LeadService {

    private final ClientRepository clientRepository;
    private final DealRepository dealRepository;

    public LeadService(ClientRepository clientRepository, DealRepository dealRepository) {
        this.clientRepository = clientRepository;
        this.dealRepository = dealRepository;
    }

    public Deal createLead(String name, String phone, String message, String source) {
        Client client = new Client();
        client.setName(name);
        client.setPhone(phone);
        client.setSource(source != null ? source : "Сайт");
        clientRepository.save(client);

        Deal deal = new Deal();
        String title = message != null ? message : "Новая заявка";
        deal.setTitle(title.length() <= 200 ? title : title.substring(0, 200));
        deal.setClient(client);
        return dealRepository.save(deal);
    }
}