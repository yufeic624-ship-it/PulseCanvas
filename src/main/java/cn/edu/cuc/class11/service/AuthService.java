package cn.edu.cuc.class11.service;

import cn.edu.cuc.class11.entity.User;

public interface AuthService {
    /**
     * 用户登录
     * @param username 用户名
     * @param password 密码
     * @return 用户对象，登录失败返回 null
     */
    User login(String username, String password);
}
