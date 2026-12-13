package kz.crm.crm;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChannelRepository extends JpaRepository<Channel, Long> {
    List<Channel> findAllByCompanyIdOrderByIdAsc(Long companyId);
    List<Channel> findAllByTypeAndActiveTrue(String type);
    Optional<Channel> findByIdAndCompanyId(Long id, Long companyId);
    Optional<Channel> findByTypeAndExternalId(String type, String externalId);
    Optional<Channel> findFirstByCompanyIdAndTypeAndActiveTrueOrderByIdAsc(Long companyId, String type);
}