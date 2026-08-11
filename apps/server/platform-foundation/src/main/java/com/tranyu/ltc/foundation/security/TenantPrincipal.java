package com.tranyu.ltc.foundation.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public record TenantPrincipal(long userId, long tenantId, long organizationId, String username, String password,
                              boolean enabled, List<? extends GrantedAuthority> authorities)
        implements UserDetails {

    public TenantPrincipal {
        authorities = List.copyOf(authorities);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
