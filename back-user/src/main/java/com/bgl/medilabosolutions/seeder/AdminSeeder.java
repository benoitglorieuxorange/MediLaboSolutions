package com.bgl.medilabosolutions.seeder;

import java.util.logging.Level;
import java.util.logging.Logger;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.bgl.medilabosolutions.dto.UserRequestDto;
import com.bgl.medilabosolutions.entities.UserEntity;
import com.bgl.medilabosolutions.enums.Role;
import com.bgl.medilabosolutions.mappers.UserMapper;
import com.bgl.medilabosolutions.repositories.UserRepository;

@Component
public class AdminSeeder implements ApplicationRunner {

    private static final Logger log = Logger.getLogger(AdminSeeder.class.getName());

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final String adminEmail;
    private final String adminPassword;

    public AdminSeeder(UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            UserMapper userMapper,
            Environment environment) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.userMapper = userMapper;
        this.adminEmail = environment.getProperty("app.admin.email", "").strip();
        this.adminPassword = environment.getProperty("app.admin.password", "").strip();
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.existsByRole(Role.ADMIN)) {
            return; // un admin existe déjà : on ne fait rien
        }
        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            log.warning("Aucun ADMIN en base et APP_ADMIN_EMAIL / APP_ADMIN_PASSWORD non définis : aucun compte créé.");
            return;
        }

        UserRequestDto dto = new UserRequestDto(
                "Admin",          // firstName
                "Admin",          // lastName
                adminEmail,       // email
                adminPassword,    // password (en clair dans le DTO)
                Role.ADMIN        // role
        );

log.log(Level.INFO, "adminEmail brut=[{0}]", adminEmail);
log.log(Level.INFO, "DTO={0}", dto);

UserEntity admin = userMapper.toEntity(dto);
log.log(Level.INFO, "Entité après mapping : email=[{0}] firstName=[{1}] lastName=[{2}] role={3}",
        new Object[]{admin.getEmail(), admin.getFirstName(), admin.getLastName(), admin.getRole()});

admin.setPassword(passwordEncoder.encode(adminPassword));

        userRepository.save(admin);
        log.log(Level.INFO, "Compte ADMIN initial créé pour {0}", adminEmail);
    }
}
