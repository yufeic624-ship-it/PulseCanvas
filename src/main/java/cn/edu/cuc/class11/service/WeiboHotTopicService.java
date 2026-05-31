package cn.edu.cuc.class11.service;

import cn.edu.cuc.class11.dto.HotTopicItem;
import cn.edu.cuc.class11.dto.HotTopicResponse;
import cn.edu.cuc.class11.entity.WeiboCookie;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class WeiboHotTopicService {

    private static final String HOT_SEARCH_URL = "https://s.weibo.com/top/summary";
    private static final Pattern ROW_PATTERN = Pattern.compile("<tr[^>]*>(.*?)</tr>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern LINK_PATTERN = Pattern.compile("<a[^>]+href=\"([^\"]+)\"[^>]*>(.*?)</a>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern HEAT_PATTERN = Pattern.compile("<span[^>]*>(.*?)</span>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final WeiboCookieService cookieService;

    public WeiboHotTopicService(WeiboCookieService cookieService) {
        this.cookieService = cookieService;
    }

    public HotTopicResponse fetchHotTopics() {
        WeiboCookie cookie = cookieService.pickCookie();
        if (cookie == null) {
            return new HotTopicResponse(false, "weibo", "Cookie池为空，请先在Cookie池中添加可用微博Cookie。", List.of());
        }
        try {
            String html = requestHotSearchPage(cookie.getCookieValue());
            List<HotTopicItem> topics = parseHotTopics(html);
            if (topics.isEmpty()) {
                String message = "未解析到微博热搜数据，请检查Cookie是否有效。";
                cookieService.markUsed(cookie, false, message);
                return new HotTopicResponse(false, "weibo", message, topics);
            }
            cookieService.markUsed(cookie, true, "热搜获取成功：" + topics.size() + "条");
            return new HotTopicResponse(true, "weibo", "success", topics);
        } catch (Exception ex) {
            cookieService.markUsed(cookie, false, ex.getMessage());
            return new HotTopicResponse(false, "weibo", "微博热搜抓取失败：" + ex.getMessage(), List.of());
        }
    }

    public HotTopicResponse testCookie(WeiboCookie cookie) {
        try {
            String html = requestHotSearchPage(cookie.getCookieValue());
            List<HotTopicItem> topics = parseHotTopics(html);
            if (topics.isEmpty()) {
                String message = "测试失败：未解析到微博热搜数据";
                cookieService.markUsed(cookie, false, message);
                return new HotTopicResponse(false, "weibo", message, topics);
            }
            String message = "测试成功：解析到 " + topics.size() + " 条热搜";
            cookieService.markUsed(cookie, true, message);
            return new HotTopicResponse(true, "weibo", message, topics);
        } catch (Exception ex) {
            String message = "测试失败：" + ex.getMessage();
            cookieService.markUsed(cookie, false, message);
            return new HotTopicResponse(false, "weibo", message, List.of());
        }
    }

    private String requestHotSearchPage(String cookie) throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(HOT_SEARCH_URL))
                .timeout(Duration.ofSeconds(12))
                .GET()
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Safari/537.36")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "zh-CN,zh;q=0.9")
                .header("Referer", "https://s.weibo.com/");

        if (cookie != null && !cookie.isBlank()) {
            builder.header("Cookie", cookie.trim());
        }

        HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("HTTP " + response.statusCode());
        }
        return response.body();
    }

    private List<HotTopicItem> parseHotTopics(String html) {
        List<HotTopicItem> topics = new ArrayList<>();
        Set<String> seenKeywords = new LinkedHashSet<>();
        Matcher rowMatcher = ROW_PATTERN.matcher(html);
        int rank = 1;

        while (rowMatcher.find() && topics.size() < 50) {
            String row = rowMatcher.group(1);
            Matcher linkMatcher = LINK_PATTERN.matcher(row);
            if (!linkMatcher.find()) {
                continue;
            }

            String href = unescapeHtml(stripTags(linkMatcher.group(1)));
            String title = cleanText(linkMatcher.group(2));
            if (title.isBlank() || href.isBlank() || title.contains("更多")) {
                continue;
            }

            String keyword = title.replace("#", "").trim();
            if (keyword.isBlank() || !seenKeywords.add(keyword)) {
                continue;
            }

            String heat = "";
            Matcher heatMatcher = HEAT_PATTERN.matcher(row);
            if (heatMatcher.find()) {
                heat = cleanText(heatMatcher.group(1));
            }

            String url = normalizeWeiboUrl(href, keyword);
            topics.add(new HotTopicItem(rank, ensureTopicTitle(keyword), keyword, url, heat, "weibo"));
            rank++;
        }

        return topics;
    }

    private String normalizeWeiboUrl(String href, String keyword) {
        if (href.startsWith("//")) {
            return "https:" + href;
        }
        if (href.startsWith("http://") || href.startsWith("https://")) {
            return href;
        }
        if (href.startsWith("/")) {
            return "https://s.weibo.com" + href;
        }
        return "https://s.weibo.com/weibo?q=" + URLEncoder.encode(keyword, StandardCharsets.UTF_8);
    }

    private String ensureTopicTitle(String keyword) {
        if (keyword.startsWith("#") && keyword.endsWith("#")) {
            return keyword;
        }
        return "#" + keyword + "#";
    }

    private String cleanText(String value) {
        return unescapeHtml(stripTags(value)).replaceAll("\\s+", " ").trim();
    }

    private String stripTags(String value) {
        return value == null ? "" : value.replaceAll("<[^>]+>", "");
    }

    private String unescapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&lt;", "<")
                .replace("&gt;", ">");
    }
}
