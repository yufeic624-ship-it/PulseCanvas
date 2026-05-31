package cn.edu.cuc.class11.controller;

import cn.edu.cuc.class11.entity.User;
import cn.edu.cuc.class11.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    @Autowired
    private AuthService authService;

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> loginRequest) {
        String username = loginRequest.get("username");
        String password = loginRequest.get("password");
        String loginRole = loginRequest.get("role");

        User user = authService.login(username, password);
        
        Map<String, Object> result = new HashMap<>();
        if (user != null && (loginRole == null || loginRole.equals(user.getRole()))) {
            // 生成简单的 token（实际项目中应该使用 JWT）
            String token = "token-" + user.getId() + "-" + System.currentTimeMillis();
            result.put("code", 200);
            result.put("message", "登录成功");
            result.put("token", token);
            result.put("user", user);
        } else {
            result.put("code", 401);
            result.put("message", "用户名、密码或登录身份错误");
        }
        
        return result;
    }
}
