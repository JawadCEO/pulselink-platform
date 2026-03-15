package com.jawad.pulselink.service.impl;

import com.jawad.pulselink.domain.event.ClinicalEventUser;
import com.jawad.pulselink.repository.ClinicalEventUserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import java.util.stream.Collectors;

@Service
public class PulseLinkUserDetailsService implements UserDetailsService {

    private final ClinicalEventUserRepository userRepository;

    public PulseLinkUserDetailsService(ClinicalEventUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        ClinicalEventUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
        return new User(
                user.getUsername(),
                user.getPasswordHash(),
                user.isActive(), true, true, true,
                user.getRoles().stream()
                        .map(r -> new SimpleGrantedAuthority(r.name()))
                        .collect(Collectors.toSet())
        );
    }
}
