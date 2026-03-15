package com.jawad.pulselink.config;

import com.jawad.pulselink.domain.event.ClinicalEventUser;
import com.jawad.pulselink.domain.event.ClinicalRole;
import com.jawad.pulselink.repository.ClinicalEventUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.Set;

/**
 * Seeds test users for integration tests.
 * Only active under the "test" profile.
 */
@Configuration
@Profile("test")
@RequiredArgsConstructor
public class TestDataConfig {

    private final ClinicalEventUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Bean
    public ApplicationRunner seedTestUsers() {
        return args -> {
            if (userRepository.existsByUsername("dr.johnson")) return;

            userRepository.save(ClinicalEventUser.builder()
                    .username("dr.johnson")
                    .passwordHash(passwordEncoder.encode("PulseLink2024!"))
                    .email("johnson@pulselink.io")
                    .displayName("Dr. Johnson")
                    .roles(Set.of(ClinicalRole.ROLE_ATTENDING_PHYSICIAN))
                    .build());

            userRepository.save(ClinicalEventUser.builder()
                    .username("sysadmin")
                    .passwordHash(passwordEncoder.encode("PulseLink2024!"))
                    .email("admin@pulselink.io")
                    .displayName("System Admin")
                    .roles(Set.of(ClinicalRole.ROLE_SYSTEM_ADMIN))
                    .build());

            userRepository.save(ClinicalEventUser.builder()
                    .username("nurse.chen")
                    .passwordHash(passwordEncoder.encode("PulseLink2024!"))
                    .email("chen@pulselink.io")
                    .displayName("Nurse Chen")
                    .roles(Set.of(ClinicalRole.ROLE_CHARGE_NURSE))
                    .build());

            System.out.println("[TestData] Seeded 3 test users");
        };
    }
}
