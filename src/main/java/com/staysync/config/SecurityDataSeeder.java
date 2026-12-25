package com.staysync.config;

import com.staysync.domain.entity.Amenity;
import com.staysync.domain.entity.HotelSetting;
import com.staysync.domain.entity.Role;
import com.staysync.domain.entity.User;
import com.staysync.domain.enums.RoleName;
import com.staysync.repository.AmenityRepository;
import com.staysync.repository.HotelSettingRepository;
import com.staysync.repository.RoleRepository;
import com.staysync.repository.UserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Component
public class SecurityDataSeeder implements ApplicationRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final HotelSettingRepository hotelSettingRepository;
    private final AmenityRepository amenityRepository;
    private final PasswordEncoder passwordEncoder;

    public SecurityDataSeeder(
            RoleRepository roleRepository,
            UserRepository userRepository,
            HotelSettingRepository hotelSettingRepository,
            AmenityRepository amenityRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.hotelSettingRepository = hotelSettingRepository;
        this.amenityRepository = amenityRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Role adminRole = ensureRole(RoleName.ADMIN, "Sistem yöneticisi - tam erişim");
        Role receptionRole = ensureRole(RoleName.RECEPTIONIST, "Resepsiyon ve rezervasyon yönetimi");
        Role housekeepingRole = ensureRole(RoleName.HOUSEKEEPING, "Kat hizmetleri ve oda temizlik yönetimi");

        ensureUser("admin", "admin123", "Sistem Yöneticisi", "admin@staysync.local", Set.of(adminRole));
        ensureUser("reception", "reception123", "Resepsiyon Görevlisi", "reception@staysync.local", Set.of(receptionRole));
        ensureUser("housekeeping", "housekeeping123", "Kat Hizmetleri Görevlisi", "housekeeping@staysync.local", Set.of(housekeepingRole));

        if (hotelSettingRepository.findBySettingKey("tax.rate").isEmpty()) {
            hotelSettingRepository.save(new HotelSetting("tax.rate", "0.10", "Varsayılan KDV oranı"));
        }
        if (hotelSettingRepository.findBySettingKey("hotel.name").isEmpty()) {
            hotelSettingRepository.save(new HotelSetting("hotel.name", "StaySync Grand Hotel", "Otel adı"));
        }
        if (amenityRepository.findByNameIgnoreCase("Wi-Fi").isEmpty()) {
            amenityRepository.save(new Amenity("Wi-Fi", "Yüksek hızlı kablosuz internet"));
        }
    }

    private Role ensureRole(RoleName roleName, String description) {
        return roleRepository.findByName(roleName)
                .orElseGet(() -> roleRepository.save(new Role(roleName, description)));
    }

    private void ensureUser(String username, String rawPassword, String fullName, String email, Set<Role> roles) {
        if (!userRepository.existsByUsernameIgnoreCase(username)) {
            User user = new User(username, passwordEncoder.encode(rawPassword), fullName, email, true);
            user.setRoles(roles);
            userRepository.save(user);
        }
    }
}
