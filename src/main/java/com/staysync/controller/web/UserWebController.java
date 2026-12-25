package com.staysync.controller.web;

import com.staysync.domain.entity.User;
import com.staysync.domain.enums.RoleName;
import com.staysync.repository.RoleRepository;
import com.staysync.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Set;

@Controller
@RequestMapping("/users")
public class UserWebController {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public UserWebController(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    public String listUsers(Model model) {
        model.addAttribute("activePage", "users");
        model.addAttribute("users", userRepository.findAll());
        model.addAttribute("roles", RoleName.values());
        return "users";
    }

    @PostMapping
    public String createUser(
            @RequestParam String username,
            @RequestParam String password,
            @RequestParam String fullName,
            @RequestParam String email,
            @RequestParam RoleName roleName,
            RedirectAttributes redirectAttributes
    ) {
        String normalizedUsername = username.trim().toLowerCase();
        if (userRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Kullanıcı adı zaten kayıtlı: " + normalizedUsername);
            return "redirect:/users";
        }
        var role = roleRepository.findByName(roleName).orElse(null);
        if (role == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Rol bulunamadı: " + roleName);
            return "redirect:/users";
        }
        User user = new User(normalizedUsername, passwordEncoder.encode(password), fullName.trim(), email.trim(), true);
        user.setRoles(Set.of(role));
        userRepository.save(user);
        redirectAttributes.addFlashAttribute("successMessage", "Kullanıcı '" + normalizedUsername + "' oluşturuldu.");
        return "redirect:/users";
    }

    @PostMapping("/{id}/toggle")
    public String toggleUser(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        userRepository.findById(id).ifPresent(user -> {
            user.setEnabled(!user.isEnabled());
            userRepository.save(user);
            redirectAttributes.addFlashAttribute("successMessage", "Kullanıcı durumu güncellendi: " + user.getUsername());
        });
        return "redirect:/users";
    }
}
