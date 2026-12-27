package com.fpt.cmls.security;

import com.fpt.cmls.modules.user.dto.UserAccess;
import com.fpt.cmls.modules.user.model.entity.User;
import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.modules.user.model.enums.UserStatus;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

@Getter
public class AuthenticatedUser implements UserDetails {

    private static final String ROLE_PREFIX = "ROLE_";

    private final Long userId;
    private final String username;
    private final String fullName;
    private final UserRole role;
    private final UserStatus status;
    private final String password;
    private final Collection<? extends GrantedAuthority> authorities;

    public AuthenticatedUser(
            Long userId,
            String username,
            String fullName,
            UserRole role,
            UserStatus status,
            String password
    ) {
        this(userId, username, fullName, role, status, password, List.of());
    }

    private AuthenticatedUser(
            Long userId,
            String username,
            String fullName,
            UserRole role,
            UserStatus status,
            String password,
            Collection<String> permissionCodes
    ) {
        this.userId = userId;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
        this.status = status != null ? status : UserStatus.ACTIVE;
        this.password = password;
        this.authorities = Stream.concat(
                        Stream.of(ROLE_PREFIX + role.name()),
                        permissionCodes.stream().filter(code -> !code.isBlank() && !code.startsWith(ROLE_PREFIX))
                )
                .map(SimpleGrantedAuthority::new)
                .toList();
    }

    public static AuthenticatedUser fromUser(User user) {
        return new AuthenticatedUser(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getRole().getCode(),
                user.getStatus(),
                user.getPasswordHash()
        );
    }

    public static AuthenticatedUser fromJwtClaims(Long userId, String username, String fullName, UserRole role) {
        return new AuthenticatedUser(userId, username, fullName, role, UserStatus.ACTIVE, null);
    }

    public static AuthenticatedUser fromUserAccess(UserAccess access) {
        return new AuthenticatedUser(access.userId(), access.username(), access.fullName(), access.role(),
                access.status(), null, access.permissionCodes());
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
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return status != UserStatus.LOCKED;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return status == UserStatus.ACTIVE;
    }
}
