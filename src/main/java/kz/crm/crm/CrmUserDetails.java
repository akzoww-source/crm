package kz.crm.crm;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class CrmUserDetails implements UserDetails {

    private final Long id;
    private final Long companyId;
    private final String companyName;
    private final String fullName;
    private final Role role;
    private final String login;
    private final String passwordHash;
    private final boolean active;

    public CrmUserDetails(Long id, Long companyId, String companyName, String fullName,
                          Role role, String login, String passwordHash, boolean active) {
        this.id = id;
        this.companyId = companyId;
        this.companyName = companyName;
        this.fullName = fullName;
        this.role = role;
        this.login = login;
        this.passwordHash = passwordHash;
        this.active = active;
    }

    public Long getId() { return id; }
    public Long getCompanyId() { return companyId; }
    public String getCompanyName() { return companyName; }
    public String getFullName() { return fullName; }
    public Role getRole() { return role; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() { return passwordHash; }

    @Override
    public String getUsername() { return login; }

    @Override
    public boolean isEnabled() { return active; }
}