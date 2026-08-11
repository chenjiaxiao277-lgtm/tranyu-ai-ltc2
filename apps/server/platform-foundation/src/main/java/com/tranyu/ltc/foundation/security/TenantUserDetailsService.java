package com.tranyu.ltc.foundation.security;

import com.tranyu.ltc.foundation.context.TenantContext;
import com.tranyu.ltc.foundation.persistence.UserCredential;
import com.tranyu.ltc.foundation.persistence.UserMapper;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class TenantUserDetailsService implements UserDetailsService {
    private final UserMapper userMapper;

    public TenantUserDetailsService(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        long tenantId = TenantContext.requireTenantId();
        UserCredential credential = userMapper.findCredential(tenantId, username);
        if (credential == null) {
            throw new UsernameNotFoundException("用户不存在");
        }
        var authorities = userMapper.findPermissionCodes(tenantId, credential.id()).stream()
                .map(SimpleGrantedAuthority::new)
                .toList();
        boolean enabled = "ACTIVE".equals(credential.status());
        return new TenantPrincipal(credential.id(), credential.tenantId(), credential.organizationId(), credential.username(),
                credential.passwordHash(), enabled, authorities);
    }
}
