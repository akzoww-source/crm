package kz.crm.crm;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class RequestLogFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger("http");

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String p = request.getRequestURI();
        return p.startsWith("/actuator") || p.endsWith(".css") || p.endsWith(".js")
                || p.endsWith(".ico") || p.endsWith(".png");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        long start = System.currentTimeMillis();
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean loggedIn = auth != null && auth.isAuthenticated()
                && !(auth instanceof AnonymousAuthenticationToken);
        String company = "-";
        if (loggedIn && auth.getPrincipal() instanceof CrmUserDetails details) {
            company = String.valueOf(details.getCompanyId());
        }
        MDC.put("user", loggedIn ? auth.getName() : "-");
        MDC.put("company", company);
        try {
            chain.doFilter(request, response);
        } finally {
            long ms = System.currentTimeMillis() - start;
            int status = response.getStatus();
            String method = request.getMethod();
            String path = request.getRequestURI();
            if (status >= 500) {
                log.error("{} {} -> {} ({} ms)", method, path, status, ms);
            } else if (status >= 400) {
                log.warn("{} {} -> {} ({} ms)", method, path, status, ms);
            } else if (!"GET".equals(method) || ms > 1000) {
                log.info("{} {} -> {} ({} ms)", method, path, status, ms);
            } else {
                log.debug("{} {} -> {} ({} ms)", method, path, status, ms);
            }
            MDC.remove("user");
            MDC.remove("company");
        }
    }
}