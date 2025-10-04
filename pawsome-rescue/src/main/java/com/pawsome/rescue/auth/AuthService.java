package com.pawsome.rescue.auth;

import com.pawsome.rescue.auth.dto.SignUpDto;
import com.pawsome.rescue.auth.entity.Credentials;
import com.pawsome.rescue.auth.entity.Role;
import com.pawsome.rescue.auth.entity.User;
import com.pawsome.rescue.auth.entity.UserRole;
import com.pawsome.rescue.auth.repository.CredentialsRepository;
import com.pawsome.rescue.auth.repository.RoleRepository;
import com.pawsome.rescue.auth.repository.UserRepository;
import com.pawsome.rescue.auth.repository.UserRoleRepository;
import com.pawsome.rescue.features.user.entity.UserStats;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CredentialsRepository credentialsRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Transactional
    public User signup(SignUpDto signUpDto) {
        if (credentialsRepository.findByUsername(signUpDto.getUsername()).isPresent()) {
            throw new IllegalArgumentException("Username already exists.");
        }
        if (userRepository.findByPhoneNumber(signUpDto.getPhoneNumber()).isPresent()) {
            throw new IllegalArgumentException("Phone number already registered.");
        }

        // 1. Create the user object
        User user = createUserFromDto(signUpDto);

        // 2. --- New, Simplified Logic ---
        // Create the initial stats and link it to the user
        UserStats initialStats = new UserStats();
        initialStats.setUser(user);
        user.setUserStats(initialStats);

        // 3. Save the user. The linked UserStats will be saved automatically.
        userRepository.save(user);

        // 4. Create and save credentials
        Credentials credentials = new Credentials();
        credentials.setUser(user);
        credentials.setUsername(signUpDto.getUsername());
        credentials.setPasswordHash(passwordEncoder.encode(signUpDto.getPassword()));
        credentials.setIsAuthorized(false);
        credentialsRepository.save(credentials);

        // 5. Assign a default role
        Role defaultRole = roleRepository.findByName(Role.RoleName.MEMBER)
                .orElseThrow(() -> new IllegalStateException("Default role 'MEMBER' not found."));
        UserRole userRole = new UserRole();
        userRole.setUser(user);
        userRole.setRole(defaultRole);
        userRoleRepository.save(userRole);

        return user;
    }

    private User createUserFromDto(SignUpDto signUpDto) {
        User user = new User();
        user.setFirstName(signUpDto.getFirstName());
        user.setLastName(signUpDto.getLastName());
        user.setPhoneNumber(signUpDto.getPhoneNumber());
        user.setAddress(signUpDto.getAddress());
        user.setMotivation(signUpDto.getMotivation());
        user.setHasVehicle(signUpDto.getHasVehicle());
        user.setVehicleType(signUpDto.getVehicleType());
        user.setCanProvideShelter(signUpDto.getCanProvideShelter());
        user.setHasMedicineBox(signUpDto.getHasMedicineBox());
        user.setLatitude(signUpDto.getLatitude());
        user.setLongitude(signUpDto.getLongitude());
        return user;
    }

    public void authenticate(String username, String password) {
        Optional<Credentials> credentials = credentialsRepository.findByUsername(username);
        if (credentials.isEmpty() || !credentials.get().getIsAuthorized()) {
            throw new IllegalStateException("User is not authorized or credentials invalid.");
        }
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(username, password)
        );
    }
}