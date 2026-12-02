package com.railconnectai.authentication;

import com.railconnectai.users.Role;
import com.railconnectai.users.RoleRepository;
import com.railconnectai.users.User;
import com.railconnectai.users.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("demo")
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoDataSeeder(UserRepository userRepository,
                          RoleRepository roleRepository,
                          PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedUserIfMissing(
                "Aarav Sharma (Demo Passenger)",
                "passenger@railconnect.demo",
                "+919876543210",
                "DemoPass@123",
                "ROLE_PASSENGER"
        );
        seedUserIfMissing(
                "System Demo Admin",
                "admin@railconnect.demo",
                "+919876543211",
                "DemoAdmin@123",
                "ROLE_SUPER_ADMIN"
        );
        seedUserIfMissing(
                "RPF Security Officer (Demo)",
                "security@railconnect.demo",
                "+919876543212",
                "DemoSec@123",
                "ROLE_SECURITY_OFFICER"
        );
        seedUserIfMissing(
                "Luggage Support Staff (Demo)",
                "luggage@railconnect.demo",
                "+919876543213",
                "DemoLug@123",
                "ROLE_LUGGAGE_SUPPORT"
        );
        seedUserIfMissing(
                "Booking Support Staff (Demo)",
                "booking@railconnect.demo",
                "+919876543214",
                "DemoBook@123",
                "ROLE_BOOKING_SUPPORT"
        );
        log.info("DEMO MODE active: Demo passenger and admin accounts verified.");
    }

    private void seedUserIfMissing(String fullName,
                                   String email,
                                   String mobile,
                                   String rawPassword,
                                   String roleName) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return;
        }
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalStateException("Missing seeded role: " + roleName));
        User user = new User(fullName, email, mobile, passwordEncoder.encode(rawPassword), true);
        user.setEmailVerified(true);
        user.setMobileVerified(true);
        user.addRole(role);
        userRepository.save(user);
    }
}
