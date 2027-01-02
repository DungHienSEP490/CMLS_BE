package com.fpt.cmls.modules.user.service.impl;

import com.fpt.cmls.modules.user.repository.UserRepository;
import com.fpt.cmls.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class UsernameUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        String normalizedUsername = username.strip().toLowerCase(Locale.ROOT);
        return userRepository.findByUsernameIgnoreCase(normalizedUsername)
                .map(AuthenticatedUser::fromUser)
                .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
    }
}
