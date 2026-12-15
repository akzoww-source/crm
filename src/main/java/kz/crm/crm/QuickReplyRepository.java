package kz.crm.crm;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface QuickReplyRepository extends JpaRepository<QuickReply, Long> {
    List<QuickReply> findAllByCompanyIdOrderByTitleAsc(Long companyId);
    Optional<QuickReply> findByIdAndCompanyId(Long id, Long companyId);
}