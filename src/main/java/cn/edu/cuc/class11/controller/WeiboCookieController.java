package cn.edu.cuc.class11.controller;

import cn.edu.cuc.class11.dto.HotTopicResponse;
import cn.edu.cuc.class11.entity.WeiboCookie;
import cn.edu.cuc.class11.service.WeiboHotTopicService;
import cn.edu.cuc.class11.service.WeiboCookieService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/weibo-cookies")
@CrossOrigin(origins = "*")
public class WeiboCookieController {

    private final WeiboCookieService cookieService;
    private final WeiboHotTopicService hotTopicService;

    public WeiboCookieController(WeiboCookieService cookieService, WeiboHotTopicService hotTopicService) {
        this.cookieService = cookieService;
        this.hotTopicService = hotTopicService;
    }

    @GetMapping
    public List<Map<String, Object>> listCookies() {
        return cookieService.listSafeCookies();
    }

    @PostMapping
    public WeiboCookie createCookie(@RequestBody WeiboCookie cookie) {
        return cookieService.saveCookie(cookie);
    }

    @PostMapping("/{id}/enabled")
    public WeiboCookie updateEnabled(@PathVariable Long id, @RequestBody Map<String, Boolean> request) {
        return cookieService.toggleCookie(id, Boolean.TRUE.equals(request.get("enabled")));
    }

    @DeleteMapping("/{id}")
    public void deleteCookie(@PathVariable Long id) {
        cookieService.deleteCookie(id);
    }

    @PostMapping("/{id}/test")
    public HotTopicResponse testCookie(@PathVariable Long id) {
        return hotTopicService.testCookie(cookieService.getCookie(id));
    }
}
