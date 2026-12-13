package kz.crm.crm;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DbUserDetailsService implements UserDetailsService {

    private final AppUserRepository users;

    public DbUserDetailsService(AppUserRepository users) {
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        AppUser user = users.findByLoginIgnoreCase(username.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Пользователь не найден"));
        Company company = user.getCompany();
        return new CrmUserDetails(user.getId(), company.getId(), company.getName(), user.getFullName(),
                user.getRole(), user.getLogin(), user.getPasswordHash(), user.isActive());
    }
}