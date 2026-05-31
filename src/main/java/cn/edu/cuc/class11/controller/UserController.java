package cn.edu.cuc.class11.controller;

import cn.edu.cuc.class11.entity.User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class UserController {

    @GetMapping("/login")
    public String login(@RequestParam String username, @RequestParam String password) {
        // 简单的登录验证逻辑
        if (username != null && !username.isEmpty() && password != null && !password.isEmpty()) {
            return "Login successful for user: " + username;
        }
        return "Login failed: invalid credentials";
    }

    @GetMapping("/logout")
    public String logout() {
        return "Logout successful";
    }
}
