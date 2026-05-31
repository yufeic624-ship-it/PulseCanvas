package cn.edu.cuc.class11.config;

import cn.edu.cuc.class11.entity.User;
import cn.edu.cuc.class11.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;

    public DataInitializer(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public void run(String... args) {
        userRepository.findByUsername("admin").map(user -> {
            if (user.getRole() == null || user.getRole().isBlank()) {
                user.setRole("ADMIN");
                return userRepository.save(user);
            }
            return user;
        }).orElseGet(() -> userRepository.save(new User("admin", "12345", "ADMIN")));
        userRepository.findByUsername("user").orElseGet(() ->
                userRepository.save(new User("user", "12345", "USER"))
        );
    }
}
