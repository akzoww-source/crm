package kz.crm.crm;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByLoginIgnoreCase(String login);
    boolean existsByLoginIgnoreCase(String login);
    List<AppUser> findAllByCompanyIdAndActiveTrueOrderByIdAsc(Long companyId);
    Optional<AppUser> findByIdAndCompanyId(Long id, Long companyId);
}