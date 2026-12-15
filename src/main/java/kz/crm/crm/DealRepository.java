package kz.crm.crm;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DealRepository extends JpaRepository<Deal, Long> {
    List<Deal> findAllByCompanyId(Long companyId);
    List<Deal> findAllByCompanyIdAndClientIdOrderByIdDesc(Long companyId, Long clientId);
    Optional<Deal> findByIdAndCompanyId(Long id, Long companyId);
}