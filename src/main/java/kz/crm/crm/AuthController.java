package kz.crm.crm;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AppUserRepository users;
    private final CompanyRepository companies;
    private final PasswordEncoder encoder;

    public AuthController(AppUserRepository users, CompanyRepository companies, PasswordEncoder encoder) {
        this.users = users;
        this.companies = companies;
        this.encoder = encoder;
    }

    @PostMapping("/auth/register")
    @Transactional
    public Map<String, Object> register(@Valid @RequestBody RegisterRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Пароль слишком длинный");
        }
        String login = request.email().trim().toLowerCase();
        if (users.existsByLoginIgnoreCase(login)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Этот email уже зарегистрирован");
        }

        Company company = new Company();
        company.setName(request.companyName().trim());
        companies.save(company);

        AppUser owner = new AppUser();
        owner.setLogin(login);
        owner.setFullName(request.fullName().trim());
        owner.setPasswordHash(encoder.encode(request.password()));
        owner.setRole(Role.OWNER);
        owner.setCompany(company);
        try {
            users.saveAndFlush(owner);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Этот email уже зарегистрирован");
        }

        log.info("Новая компания {} и владелец {}", company.getId(), owner.getId());
        return Map.of("ok", true);
    }

    @GetMapping("/me")
    public Map<String, Object> me(@AuthenticationPrincipal CrmUserDetails me) {
        return Map.of(
                "id", me.getId(),
                "login", me.getUsername(),
                "fullName", me.getFullName(),
                "role", me.getRole().name(),
                "companyId", me.getCompanyId(),
                "companyName", me.getCompanyName());
    }
}