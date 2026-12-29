package com.wtn.bank.common;

import org.springframework.security.oauth2.jwt.Jwt;

/** Reads who is calling from the verified token. Never trust an id sent in the request body. */
public record CurrentUser(Long id, String username, boolean admin) {

    public static CurrentUser of(Jwt jwt) {
        Number id = jwt.getClaim("userId");
        return new CurrentUser(id.longValue(), jwt.getSubject(), "ADMIN".equals(jwt.getClaimAsString("role")));
    }
}
