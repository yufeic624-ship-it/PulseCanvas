package cn.edu.cuc.class11.service;

public interface UserService {

    /**
     * 用户登录
     * @param username 用户名
     * @param password 密码
     * @return 登录结果消息
     */
    String login(String username, String password);

    /**
     * 用户登出
     * @return 登出结果消息
     */
    String logout();
}
