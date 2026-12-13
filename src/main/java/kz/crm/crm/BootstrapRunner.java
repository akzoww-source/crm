package kz.crm.crm;

import org.springframework.core.annotation.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Order(1)
@Component
public class BootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapRunner.class);

    private final AppUserRepository users;
    private final CompanyRepository companies;
    private final PasswordEncoder encoder;
    private final String adminLogin;
    private final String adminPassword;

    public BootstrapRunner(AppUserRepository users, CompanyRepository companies, PasswordEncoder encoder,
                           @Value("${crm.admin.username:}") String adminLogin,
                           @Value("${crm.admin.password:}") String adminPassword) {
        this.users = users;
        this.companies = companies;
        this.encoder = encoder;
        this.adminLogin = adminLogin;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            return;
        }
        if (adminLogin.isBlank() || adminPassword.isBlank()) {
            log.warn("Пользователей нет, а CRM_ADMIN_USER и CRM_ADMIN_PASSWORD не заданы. "
                    + "Создайте компанию на странице /register.html");
            return;
        }
        Company company = new Company();
        company.setName("Моя компания");
        companies.save(company);

        AppUser owner = new AppUser();
        owner.setLogin(adminLogin.trim().toLowerCase());
        owner.setFullName("Владелец");
        owner.setPasswordHash(encoder.encode(adminPassword));
        owner.setRole(Role.OWNER);
        owner.setCompany(company);
        users.save(owner);

        log.info("Создан первый владелец {} в компании {}", owner.getLogin(), company.getId());
    }
}