package kz.crm.crm;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {
    Optional<Conversation> findByClientIdAndChannelRefId(Long clientId, Long channelId);
    Optional<Conversation> findByIdAndCompanyId(Long id, Long companyId);
    List<Conversation> findAllByCompanyIdOrderByLastMessageAtDesc(Long companyId);

    @Modifying
    @Transactional
    @Query("update Conversation c set c.channelRef = :channel where c.company.id = :companyId and c.channelRef is null")
    int attachChannel(@Param("companyId") Long companyId, @Param("channel") Channel channel);
}