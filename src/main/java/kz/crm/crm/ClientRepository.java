package kz.crm.crm;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClientRepository extends JpaRepository<Client, Long> {
    List<Client> findAllByCompanyId(Long companyId);
    Optional<Client> findByCompanyIdAndTelegramChatId(Long companyId, Long telegramChatId);
    long countByCompanyId(Long companyId);
}