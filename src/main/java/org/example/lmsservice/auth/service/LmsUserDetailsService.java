package org.example.lmsservice.auth.service;

import lombok.RequiredArgsConstructor;
import org.example.lmsservice.user.entity.LmsUser;
import org.example.lmsservice.user.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LmsUserDetailsService implements UserDetailsService {
    private final UserRepository userRepository;

    @Override
    public LmsUser loadUserByUsername(String username) throws UsernameNotFoundException {
        return userRepository.findByEmailIgnoreCase(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }
}