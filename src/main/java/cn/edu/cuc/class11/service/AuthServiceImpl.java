package cn.edu.cuc.class11.service;

import cn.edu.cuc.class11.entity.User;
import cn.edu.cuc.class11.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private UserRepository userRepository;

    @Override
    public User login(String username, String password) {
        // 根据用户名和密码查询用户
        return userRepository.findByUsernameAndPassword(username, password).orElse(null);
    }
}
