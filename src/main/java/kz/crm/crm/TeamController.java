package kz.crm.crm;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/team")
public class TeamController {

    private static final Logger log = LoggerFactory.getLogger(TeamController.class);

    private final AppUserRepository users;
    private final CompanyRepository companies;
    private final PasswordEncoder encoder;

    public TeamController(AppUserRepository users, CompanyRepository companies, PasswordEncoder encoder) {
        this.users = users;
        this.companies = companies;
        this.encoder = encoder;
    }

    @GetMapping
    public List<Map<String, Object>> list(@AuthenticationPrincipal CrmUserDetails me) {
        return users.findAllByCompanyIdAndActiveTrueOrderByIdAsc(me.getCompanyId()).stream().map(this::view).toList();
    }

    @PostMapping
    public Map<String, Object> create(@Valid @RequestBody CreateUserRequest request,
                                      @AuthenticationPrincipal CrmUserDetails me) {
        Permissions.requireOwner(me);
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Пароль слишком длинный");
        }
        String login = request.email().trim().toLowerCase();
        if (users.existsByLoginIgnoreCase(login)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Этот email уже зарегистрирован");
        }
        AppUser user = new AppUser();
        user.setLogin(login);
        user.setFullName(request.fullName().trim());
        user.setPasswordHash(encoder.encode(request.password()));
        user.setRole(Role.MANAGER);
        user.setCompany(companies.getReferenceById(me.getCompanyId()));
        try {
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Этот email уже зарегистрирован");
        }
        log.info("Добавлен сотрудник {} в компанию {}", user.getId(), me.getCompanyId());
        return view(user);
    }

    private Map<String, Object> view(AppUser user) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", user.getId());
        map.put("fullName", user.getFullName());
        map.put("login", user.getLogin());
        map.put("role", user.getRole().name());
        return map;
    }
}