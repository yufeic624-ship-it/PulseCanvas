package cn.edu.cuc.class11.service;

import cn.edu.cuc.class11.entity.Topic;
import cn.edu.cuc.class11.entity.WeiboCookie;
import cn.edu.cuc.class11.entity.WeiboComment;
import cn.edu.cuc.class11.repository.WeiboCommentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class WeiboCrawlService {

    private static final Pattern CARD_TEXT_PATTERN = Pattern.compile("\"text\"\\s*:\\s*\"(.*?)\"", Pattern.DOTALL);
    private static final Pattern HTML_FEED_PATTERN = Pattern.compile("<p[^>]*class=\"[^\"]*txt[^\"]*\"[^>]*>(.*?)</p>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern ALT_TEXT_PATTERN = Pattern.compile("<div[^>]*class=\"[^\"]*content[^\"]*\"[^>]*>(.*?)</div>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern FEED_CARD_PATTERN = Pattern.compile("<!--card-wrap-->\\s*(<div[^>]*class=\"[^\"]*card-wrap[^\"]*\"[^>]*>.*?<!--/card-wrap-->)", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern USER_NAME_PATTERN = Pattern.compile("<a[^>]*class=\"[^\"]*name[^\"]*\"[^>]*>(.*?)</a>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern NICK_NAME_PATTERN = Pattern.compile("nick-name=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern HREF_PATTERN = Pattern.compile("<a[^>]*href=\"([^\"]+)\"[^>]*>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern COPY_URL_PATTERN = Pattern.compile("copyurl\\('([^']+)'\\)", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern LIKE_COUNT_PATTERN = Pattern.compile("woo-like-count\"[^>]*>\\s*(\\d+)", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern ACTION_LIKE_PATTERN = Pattern.compile("(赞|点赞)\\s*(\\d+)?", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern TIME_PATTERN = Pattern.compile("(\\d{4}年\\d{1,2}月\\d{1,2}日\\s*\\d{1,2}:\\d{2}|\\d{1,2}月\\d{1,2}日\\s*\\d{1,2}:\\d{2}|今天\\s*\\d{1,2}:\\d{2}|昨天\\s*\\d{1,2}:\\d{2})");
    private static final int SAFETY_MAX_LOOKBACK_DAYS = 3650;
    private static final int STOP_AFTER_EMPTY_DAYS = 14;
    private static final int PAGES_PER_DAY = 10;

    @Autowired
    private WeiboCommentRepository commentRepository;

    @Autowired
    private WeiboCookieService cookieService;

    @Autowired
    private TextCleanService textCleanService;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public int crawlTopic(Topic topic) throws IOException, InterruptedException {
        return crawlTopic(topic, null);
    }

    public int crawlTopic(Topic topic, CrawlProgressListener progressListener) throws IOException, InterruptedException {
        if (cookieService.listEnabledCookies().isEmpty()) {
            throw new IOException("Cookie池为空，请先添加可用微博Cookie");
        }
        List<WeiboComment> comments = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        String keyword = getKeyword(topic);
        String lastError = null;

        int emptyDays = 0;
        for (int dayOffset = 0; dayOffset < SAFETY_MAX_LOOKBACK_DAYS && emptyDays < STOP_AFTER_EMPTY_DAYS; dayOffset++) {
            ensureNotCancelled(progressListener);
            LocalDate date = LocalDate.now().minusDays(dayOffset);
            int beforeDayCount = comments.size();
            notifyProgress(progressListener, dayOffset, emptyDays, date, 0, comments.size());
            for (int page = 1; page <= PAGES_PER_DAY; page++) {
                ensureNotCancelled(progressListener);
                List<WeiboCookie> cookies = cookieService.listEnabledCookies();
                if (cookies.isEmpty()) {
                    throw new IOException("Cookie池为空，请先添加可用微博Cookie");
                }
                notifyProgress(progressListener, dayOffset, emptyDays, date, page, comments.size(), cookies.size());
                for (WeiboCookie cookie : cookies) {
                    ensureNotCancelled(progressListener);
                    try {
                        String html = requestSearchPage(keyword, date, page, cookie.getCookieValue());
                        parseComments(topic, html, date, comments, seen);
                        cookieService.markUsed(cookie, true, "采集中：已解析" + comments.size() + "条");
                        notifyProgress(progressListener, dayOffset, emptyDays, date, page, comments.size(), cookies.size());
                        Thread.sleep(650);
                    } catch (IOException ex) {
                        lastError = ex.getMessage();
                        cookieService.markUsed(cookie, false, lastError);
                        if (ex.getMessage() != null && ex.getMessage().contains("HTTP 418")) {
                            Thread.sleep(1200);
                            continue;
                        }
                        if (!comments.isEmpty()) {
                            continue;
                        }
                        throw ex;
                    }
                }
            }
            if (comments.size() == beforeDayCount) {
                emptyDays++;
            } else {
                emptyDays = 0;
            }
            notifyProgress(progressListener, dayOffset + 1, emptyDays, date, PAGES_PER_DAY, comments.size());
        }
        if (comments.isEmpty()) {
            String message = lastError != null ? "未抓取到可用微博内容：" + lastError : "未抓取到可用微博内容，请检查Cookie是否有效或稍后重试";
            throw new IOException(message);
        }
        commentRepository.saveAll(comments);
        return comments.size();
    }

    private void notifyProgress(CrawlProgressListener listener, int dayOffset, int emptyDays, LocalDate date, int page, int crawledCount) {
        notifyProgress(listener, dayOffset, emptyDays, date, page, crawledCount, null);
    }

    private void notifyProgress(CrawlProgressListener listener, int dayOffset, int emptyDays, LocalDate date, int page, int crawledCount, Integer cookieCount) {
        if (listener == null) {
            return;
        }
        float dayProgress = dayOffset + (Math.max(page, 1) / (float) PAGES_PER_DAY);
        int emptyProgress = Math.min(95, Math.round(emptyDays * 95.0f / STOP_AFTER_EMPTY_DAYS));
        int scanProgress = Math.min(95, Math.round(dayProgress * 95.0f / SAFETY_MAX_LOOKBACK_DAYS));
        int activeProgress = Math.min(95, Math.round(dayProgress * 95.0f / (STOP_AFTER_EMPTY_DAYS + 1)));
        int percent = Math.max(emptyProgress, scanProgress);
        if (crawledCount > 0) {
            percent = Math.max(percent, activeProgress);
        }
        String message = "正在采集 " + date + " 第 " + Math.max(page, 1) + "/" + PAGES_PER_DAY + " 页"
                + (cookieCount == null ? "" : "，轮询 " + cookieCount + " 个Cookie")
                + "，已解析 " + crawledCount + " 条";
        listener.onProgress(percent, message, crawledCount);
    }

    private void ensureNotCancelled(CrawlProgressListener listener) {
        if (listener != null && listener.isCancelled()) {
            throw new CrawlCancelledException();
        }
    }

    public interface CrawlProgressListener {
        void onProgress(int percent, String message, int crawledCount);

        default boolean isCancelled() {
            return false;
        }
    }

    public static class CrawlCancelledException extends RuntimeException {
    }

    private String getKeyword(Topic topic) {
        String keyword = topic.getKeyword();
        if (keyword == null || keyword.isBlank()) {
            keyword = topic.getTopicName();
        }
        return keyword == null ? "" : keyword.replace("#", "").trim();
    }

    private String requestSearchPage(String keyword, LocalDate date, int page, String cookie) throws IOException, InterruptedException {
        LocalDate nextDate = date.plusDays(1);
        String encodedKeyword = URLEncoder.encode(keyword, StandardCharsets.UTF_8);
        String url = "https://s.weibo.com/weibo?q=" + encodedKeyword
                + "&typeall=1&suball=1&timescope=custom:"
                + date + ":" + nextDate
                + "&Refer=g&page=" + page;

        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(url))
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
            throw new IOException("微博搜索请求失败：HTTP " + response.statusCode());
        }
        return response.body();
    }

    private void parseComments(Topic topic, String html, LocalDate date, List<WeiboComment> comments, Set<String> seen) {
        collectFeedCards(topic, html, date, comments, seen);
        collectJsonText(topic, html, date, comments, seen);
        collectHtmlText(topic, html, date, comments, seen, HTML_FEED_PATTERN);
        collectHtmlText(topic, html, date, comments, seen, ALT_TEXT_PATTERN);
    }

    private void collectFeedCards(Topic topic, String html, LocalDate date, List<WeiboComment> comments, Set<String> seen) {
        Matcher matcher = FEED_CARD_PATTERN.matcher(html);
        while (matcher.find()) {
            String card = matcher.group(1);
            String content = extractFirstText(card, HTML_FEED_PATTERN);
            if (content.isBlank()) {
                content = extractFirstText(card, ALT_TEXT_PATTERN);
            }
            content = cleanText(content);
            if (backfillExistingComment(topic, content, card, date, comments.size())) {
                continue;
            }
            WeiboComment comment = buildComment(topic, content, date, comments.size(), seen);
            if (comment == null) {
                continue;
            }
            enrichCommentFromCard(comment, card, date, comments.size());
            comments.add(comment);
        }
    }

    private void collectJsonText(Topic topic, String html, LocalDate date, List<WeiboComment> comments, Set<String> seen) {
        Matcher matcher = CARD_TEXT_PATTERN.matcher(html);
        while (matcher.find()) {
            String content = cleanText(unescapeJson(matcher.group(1)));
            addComment(topic, content, date, comments, seen);
        }
    }

    private void collectHtmlText(Topic topic, String html, LocalDate date, List<WeiboComment> comments, Set<String> seen, Pattern pattern) {
        Matcher matcher = pattern.matcher(html);
        while (matcher.find()) {
            String content = cleanText(matcher.group(1));
            addComment(topic, content, date, comments, seen);
        }
    }

    private void addComment(Topic topic, String content, LocalDate date, List<WeiboComment> comments, Set<String> seen) {
        WeiboComment comment = buildComment(topic, content, date, comments.size(), seen);
        if (comment != null) {
            comments.add(comment);
        }
    }

    private WeiboComment buildComment(Topic topic, String content, LocalDate date, int index, Set<String> seen) {
        String fingerprint = content.length() > 120 ? content.substring(0, 120) : content;
        if (textCleanService.isUselessContent(content) || !seen.add(fingerprint)) {
            return null;
        }

        String commentId = buildCommentId(topic, fingerprint);
        if (commentRepository.findByCommentId(commentId).isPresent()) {
            return null;
        }
        WeiboComment comment = new WeiboComment();
        comment.setTopicId(topic.getId());
        comment.setCommentId(commentId);
        comment.setContent(content);
        comment.setCleanContent(content);
        comment.setPublishTime(date.atTime(10 + (index % 10), (index * 7) % 60));
        comment.setSentimentLabel(guessSentiment(content));
        comment.setLikeCount(0);
        return comment;
    }

    private boolean backfillExistingComment(Topic topic, String content, String card, LocalDate date, int index) {
        String fingerprint = content.length() > 120 ? content.substring(0, 120) : content;
        if (textCleanService.isUselessContent(content)) {
            return true;
        }
        return commentRepository.findByCommentId(buildCommentId(topic, fingerprint)).map(existing -> {
            enrichCommentFromCard(existing, card, date, index);
            existing.setCleanContent(content);
            existing.setContent(content);
            commentRepository.save(existing);
            return true;
        }).orElse(false);
    }

    private String buildCommentId(Topic topic, String fingerprint) {
        return "WB-" + topic.getId() + "-" + Integer.toHexString(fingerprint.hashCode());
    }

    private void enrichCommentFromCard(WeiboComment comment, String card, LocalDate date, int index) {
        String userName = extractUserName(card);
        String postUrl = extractPostUrl(card);
        Integer likeCount = extractLikeCount(card);
        if (userName != null && !userName.isBlank()) {
            comment.setUserName(userName);
        }
        if (postUrl != null && !postUrl.isBlank()) {
            comment.setPostUrl(postUrl);
        }
        if (likeCount != null) {
            comment.setLikeCount(likeCount);
        }
        comment.setPublishTime(extractPublishTime(card, date, index));
    }

    private String extractFirstText(String html, Pattern pattern) {
        Matcher matcher = pattern.matcher(html);
        return matcher.find() ? matcher.group(1) : "";
    }

    private String extractUserName(String card) {
        Matcher nickMatcher = NICK_NAME_PATTERN.matcher(card);
        if (nickMatcher.find()) {
            return cleanText(nickMatcher.group(1));
        }
        Matcher matcher = USER_NAME_PATTERN.matcher(card);
        return matcher.find() ? cleanText(matcher.group(1)) : "";
    }

    private String extractPostUrl(String card) {
        Matcher copyMatcher = COPY_URL_PATTERN.matcher(card);
        if (copyMatcher.find()) {
            return normalizeUrl(copyMatcher.group(1));
        }
        Matcher matcher = HREF_PATTERN.matcher(card);
        while (matcher.find()) {
            String href = decodeUnicode(matcher.group(1)).replace("\\/", "/");
            if (href.contains("refer_flag") && href.matches(".*weibo\\.com/\\d+/[A-Za-z0-9]+.*")) {
                return normalizeUrl(href);
            }
        }
        return "";
    }

    private String normalizeUrl(String href) {
        if (href.startsWith("//")) {
            return "https:" + href;
        }
        if (href.startsWith("/")) {
            return "https://weibo.com" + href;
        }
        return href;
    }

    private Integer extractLikeCount(String card) {
        Matcher likeMatcher = LIKE_COUNT_PATTERN.matcher(card);
        if (likeMatcher.find()) {
            return parseCount(likeMatcher.group(1));
        }
        String plain = cleanText(card);
        Matcher matcher = ACTION_LIKE_PATTERN.matcher(plain);
        int last = 0;
        while (matcher.find()) {
            if (matcher.group(2) != null) {
                last = parseCount(matcher.group(2));
            }
        }
        return last;
    }

    private int parseCount(String value) {
        if (value == null || value.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private LocalDateTime extractPublishTime(String card, LocalDate fallbackDate, int index) {
        String plain = cleanText(card);
        Matcher matcher = TIME_PATTERN.matcher(plain);
        if (matcher.find()) {
            String value = matcher.group(1).replace(" ", "");
            try {
                if (value.startsWith("今天")) {
                    String[] hm = value.substring(2).split(":");
                    return LocalDate.now().atTime(Integer.parseInt(hm[0]), Integer.parseInt(hm[1]));
                }
                if (value.startsWith("昨天")) {
                    String[] hm = value.substring(2).split(":");
                    return LocalDate.now().minusDays(1).atTime(Integer.parseInt(hm[0]), Integer.parseInt(hm[1]));
                }
                if (value.contains("年")) {
                    String normalized = value.replace("年", "-").replace("月", "-").replace("日", " ");
                    return LocalDateTime.parse(normalized.replace(" ", "T"));
                }
                String normalized = value.replace("月", "-").replace("日", " ");
                return LocalDateTime.parse(LocalDate.now().getYear() + "-" + normalized.replace(" ", "T"));
            } catch (Exception ignored) {
            }
        }
        return fallbackDate.atTime(10 + (index % 10), (index * 7) % 60);
    }

    private String guessSentiment(String content) {
        String negativeWords = "差|坏|失望|抵制|恶心|不满|问题|风险|失败|糟糕|担心|离谱";
        String positiveWords = "支持|喜欢|不错|很好|期待|厉害|优秀|放心|满意|赞";
        if (content.matches(".*(" + negativeWords + ").*")) {
            return "负面";
        }
        if (content.matches(".*(" + positiveWords + ").*")) {
            return "正面";
        }
        return "中性";
    }

    private String cleanText(String value) {
        return textCleanService.cleanWeiboText(decodeUnicode(value));
    }

    private String unescapeJson(String value) {
        return decodeUnicode(value).replace("\\/", "/")
                .replace("\\\"", "\"")
                .replace("\\n", " ")
                .replace("\\t", " ");
    }

    private String decodeUnicode(String value) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            if (i + 5 < value.length() && value.charAt(i) == '\\' && value.charAt(i + 1) == 'u') {
                String hex = value.substring(i + 2, i + 6);
                try {
                    builder.append((char) Integer.parseInt(hex, 16));
                    i += 5;
                    continue;
                } catch (NumberFormatException ignored) {
                }
            }
            builder.append(value.charAt(i));
        }
        return builder.toString();
    }
}
