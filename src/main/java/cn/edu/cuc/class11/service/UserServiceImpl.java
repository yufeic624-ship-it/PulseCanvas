package cn.edu.cuc.class11.service;

import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl implements UserService {

    @Override
    public String login(String username, String password) {
        // 简单的登录验证逻辑
        if (username != null && !username.isEmpty() && password != null && !password.isEmpty()) {
            return "Login successful for user: " + username;
        }
        return "Login failed: invalid credentials";
    }

    @Override
    public String logout() {
        return "Logout successful";
    }
}
