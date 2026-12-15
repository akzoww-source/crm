package kz.crm.crm;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class Permissions {

    private Permissions() {
    }

    public static void requireOwner(CrmUserDetails me) {
        if (me.getRole() != Role.OWNER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Это действие доступно только владельцу");
        }
    }
}