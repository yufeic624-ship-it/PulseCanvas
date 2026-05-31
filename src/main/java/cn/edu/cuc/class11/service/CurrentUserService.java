package cn.edu.cuc.class11.service;

import cn.edu.cuc.class11.entity.User;
import cn.edu.cuc.class11.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User getCurrentUser(HttpServletRequest request) {
        Long userId = parseUserId(request);
        if (userId == null) {
            return null;
        }
        return userRepository.findById(userId).orElse(null);
    }

    public Long getCurrentUserId(HttpServletRequest request) {
        User user = getCurrentUser(request);
        return user == null ? 1L : user.getId();
    }

    public boolean isAdmin(HttpServletRequest request) {
        User user = getCurrentUser(request);
        return user != null && "ADMIN".equals(user.getRole());
    }

    private Long parseUserId(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer token-")) {
            return null;
        }
        String token = authorization.substring("Bearer token-".length());
        int splitIndex = token.indexOf("-");
        if (splitIndex <= 0) {
            return null;
        }
        try {
            return Long.parseLong(token.substring(0, splitIndex));
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
