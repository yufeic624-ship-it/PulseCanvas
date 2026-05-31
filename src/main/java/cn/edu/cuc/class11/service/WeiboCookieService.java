package cn.edu.cuc.class11.service;

import cn.edu.cuc.class11.entity.WeiboCookie;
import cn.edu.cuc.class11.repository.WeiboCookieRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class WeiboCookieService {

    private final WeiboCookieRepository cookieRepository;

    public WeiboCookieService(WeiboCookieRepository cookieRepository) {
        this.cookieRepository = cookieRepository;
    }

    public List<Map<String, Object>> listSafeCookies() {
        return cookieRepository.findAll().stream().map(this::toSafeMap).toList();
    }

    public WeiboCookie saveCookie(WeiboCookie cookie) {
        cookie.setCookieValue(cookie.getCookieValue().trim());
        if (cookie.getEnabled() == null) {
            cookie.setEnabled(true);
        }
        if (cookie.getName() == null || cookie.getName().isBlank()) {
            cookie.setName("微博Cookie");
        }
        return cookieRepository.save(cookie);
    }

    public void deleteCookie(Long id) {
        cookieRepository.deleteById(id);
    }

    public WeiboCookie toggleCookie(Long id, Boolean enabled) {
        WeiboCookie cookie = cookieRepository.findById(id).orElseThrow();
        cookie.setEnabled(enabled);
        return cookieRepository.save(cookie);
    }

    public WeiboCookie getCookie(Long id) {
        return cookieRepository.findById(id).orElseThrow();
    }

    public WeiboCookie pickCookie() {
        List<WeiboCookie> cookies = cookieRepository.findByEnabledTrueOrderByLastUsedTimeAscIdAsc();
        if (cookies.isEmpty()) {
            return null;
        }
        return cookies.get(0);
    }

    public List<WeiboCookie> listEnabledCookies() {
        return cookieRepository.findByEnabledTrueOrderByLastUsedTimeAscIdAsc();
    }

    public void markUsed(WeiboCookie cookie, boolean success, String message) {
        if (cookie == null) {
            return;
        }
        cookie.setLastUsedTime(LocalDateTime.now());
        cookie.setLastStatus(success ? "success" : "failed");
        cookie.setLastMessage(message == null ? null : message.substring(0, Math.min(message.length(), 500)));
        cookieRepository.save(cookie);
    }

    private Map<String, Object> toSafeMap(WeiboCookie cookie) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", cookie.getId());
        map.put("name", cookie.getName());
        map.put("enabled", cookie.getEnabled());
        map.put("lastUsedTime", cookie.getLastUsedTime());
        map.put("lastStatus", cookie.getLastStatus());
        map.put("lastMessage", cookie.getLastMessage());
        map.put("createTime", cookie.getCreateTime());
        map.put("summary", maskCookie(cookie.getCookieValue()));
        return map;
    }

    private String maskCookie(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String firstPart = value.split(";")[0].trim();
        if (firstPart.length() <= 16) {
            return firstPart + "; ...";
        }
        return firstPart.substring(0, 16) + "...; ...";
    }
}
