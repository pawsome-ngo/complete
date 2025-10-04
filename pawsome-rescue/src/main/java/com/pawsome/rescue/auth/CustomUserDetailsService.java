package com.pawsome.rescue.auth;

import com.pawsome.rescue.auth.entity.Credentials;
import com.pawsome.rescue.auth.entity.UserRole;
import com.pawsome.rescue.auth.repository.CredentialsRepository;
import com.pawsome.rescue.auth.repository.UserRoleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    @Autowired
    private CredentialsRepository credentialsRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Optional<Credentials> credentialsOptional = credentialsRepository.findByUsername(username);

        if (credentialsOptional.isEmpty()) {
            throw new UsernameNotFoundException("User not found with username: " + username);
        }

        Credentials credentials = credentialsOptional.get();

        if (!credentials.getIsAuthorized()) {
            throw new UsernameNotFoundException("User is not authorized.");
        }

        // Fetch user roles from the database
        Long id = credentials.getUser().getId();
        List<UserRole> userRoles = userRoleRepository.findByUserId(id);

        List<GrantedAuthority> authorities = userRoles.stream()
                // FIX: Add "ROLE_" prefix to align with Spring Security conventions
                .map(userRole -> new SimpleGrantedAuthority("ROLE_" + userRole.getRole().getName().toString()))
                .collect(Collectors.toList());

        return new org.springframework.security.core.userdetails.User(
                credentials.getUsername(),
                credentials.getPasswordHash(),
                authorities
        );
    }
}