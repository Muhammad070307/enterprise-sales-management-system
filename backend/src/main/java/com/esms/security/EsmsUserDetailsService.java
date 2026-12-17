package com.esms.security;

import com.esms.users.AppUserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EsmsUserDetailsService implements UserDetailsService {

    private final AppUserRepository userRepository;

    public EsmsUserDetailsService(AppUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) {
        return userRepository.findByEmailIgnoreCase(email.trim())
                .map(EsmsUserDetails::new)
                .orElseThrow(() ->
                        new UsernameNotFoundException("Invalid email or password."));
    }
}