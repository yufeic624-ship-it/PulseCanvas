package cn.edu.cuc.class11.service;

import cn.edu.cuc.class11.entity.Topic;
import cn.edu.cuc.class11.entity.WeiboComment;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
public class AnalysisReportService {

    private static final List<String> RISK_WORDS = List.of(
            "投诉", "抵制", "造假", "道歉", "维权", "报警", "退钱", "退款", "封杀", "欺骗",
            "失望", "恶心", "离谱", "责任", "隐瞒", "事故", "争议", "质疑", "不满", "风险"
    );

    private static final Set<String> STOP_WORDS = Set.of(
            "这个", "那个", "什么", "没有", "不是", "还是", "就是", "可以", "已经", "因为",
            "所以", "但是", "如果", "真的", "现在", "大家", "一个", "一下", "微博", "话题",
            "评论", "转发", "视频", "网页", "全文", "展开", "收起", "来自", "今天", "昨天"
    );

    private final TextCleanService textCleanService;

    public AnalysisReportService(TextCleanService textCleanService) {
        this.textCleanService = textCleanService;
    }

    public Map<String, Object> buildReport(Topic topic, List<WeiboComment> comments) {
        List<WeiboComment> cleanComments = comments.stream()
                .filter(comment -> normalizeContent(comment).length() >= 2)
                .toList();

        long total = cleanComments.size();
        long positive = countSentiment(cleanComments, "正面");
        long neutral = countSentiment(cleanComments, "中性");
        long negative = countSentiment(cleanComments, "负面");
        List<Map<String, Object>> trend = buildTrend(cleanComments);
        Map<String, Object> peak = findPeak(trend);
        List<Map<String, Object>> keywords = extractKeywords(cleanComments, topic, 20);
        List<WeiboComment> riskComments = findRiskComments(cleanComments);
        List<Map<String, Object>> riskWords = extractRiskWords(cleanComments);
        List<Map<String, Object>> clusters = clusterOpinions(cleanComments, topic);

        double negativeRate = total == 0 ? 0 : negative * 1.0 / total;
        double riskRate = total == 0 ? 0 : riskComments.size() * 1.0 / total;
        String riskLevel = calculateRiskLevel(negativeRate, riskRate, riskWords.size(), cleanComments, peak);
        String stage = inferStage(trend);
        String conclusion = buildConclusion(topic, total, negativeRate, riskLevel, stage, peak);

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("topic", toTopicMap(topic));
        report.put("total", total);
        report.put("positive", positive);
        report.put("neutral", neutral);
        report.put("negative", negative);
        report.put("positiveRate", rate(positive, total));
        report.put("neutralRate", rate(neutral, total));
        report.put("negativeRate", rate(negative, total));
        report.put("riskLevel", riskLevel);
        report.put("stage", stage);
        report.put("conclusion", conclusion);
        report.put("dateRange", buildDateRange(cleanComments));
        report.put("trend", trend);
        report.put("peak", peak);
        report.put("keywords", keywords);
        report.put("riskWords", riskWords);
        report.put("riskComments", toCommentMaps(riskComments, 8));
        report.put("representativeComments", toCommentMaps(selectRepresentativeComments(cleanComments), 8));
        report.put("clusters", clusters);
        report.put("evidenceLinks", buildEvidenceLinks(topic, cleanComments));
        return report;
    }

    private Map<String, Object> toTopicMap(Topic topic) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", topic.getId());
        map.put("topicName", topic.getTopicName());
        map.put("keyword", topic.getKeyword());
        map.put("topicUrl", topic.getTopicUrl());
        map.put("createTime", topic.getCreateTime());
        return map;
    }

    private long countSentiment(List<WeiboComment> comments, String sentiment) {
        return comments.stream().filter(comment -> sentiment.equals(comment.getSentimentLabel())).count();
    }

    private double rate(long value, long total) {
        return total == 0 ? 0 : Math.round(value * 1000.0 / total) / 10.0;
    }

    private String normalizeContent(WeiboComment comment) {
        String content = comment.getCleanContent() != null ? comment.getCleanContent() : comment.getContent();
        return textCleanService.cleanWeiboText(content == null ? "" : content);
    }

    private List<Map<String, Object>> buildTrend(List<WeiboComment> comments) {
        Map<String, Long> countMap = comments.stream()
                .filter(comment -> comment.getPublishTime() != null)
                .collect(Collectors.groupingBy(
                        comment -> comment.getPublishTime().toLocalDate().toString(),
                        TreeMap::new,
                        Collectors.counting()
                ));
        return countMap.entrySet().stream().map(entry -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", entry.getKey());
            item.put("count", entry.getValue());
            return item;
        }).toList();
    }

    private Map<String, Object> findPeak(List<Map<String, Object>> trend) {
        if (trend.isEmpty()) {
            return Map.of("date", "", "count", 0L);
        }
        return trend.stream()
                .max(Comparator.comparingLong(item -> Number.class.cast(item.get("count")).longValue()))
                .orElse(trend.get(0));
    }

    private Map<String, Object> buildDateRange(List<WeiboComment> comments) {
        List<LocalDate> dates = comments.stream()
                .filter(comment -> comment.getPublishTime() != null)
                .map(comment -> comment.getPublishTime().toLocalDate())
                .sorted()
                .toList();
        Map<String, Object> range = new LinkedHashMap<>();
        range.put("start", dates.isEmpty() ? "" : dates.get(0).toString());
        range.put("end", dates.isEmpty() ? "" : dates.get(dates.size() - 1).toString());
        range.put("days", dates.stream().distinct().count());
        return range;
    }

    private List<Map<String, Object>> extractKeywords(List<WeiboComment> comments, Topic topic, int limit) {
        Map<String, Integer> counts = new HashMap<>();
        Set<String> topicWords = buildTopicWords(topic);
        for (WeiboComment comment : comments) {
            for (String token : tokenize(normalizeContent(comment))) {
                if (!STOP_WORDS.contains(token) && !topicWords.contains(token)) {
                    counts.merge(token, 1, Integer::sum);
                }
            }
        }
        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(limit)
                .map(entry -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("word", entry.getKey());
                    item.put("count", entry.getValue());
                    return item;
                }).toList();
    }

    private Set<String> buildTopicWords(Topic topic) {
        Set<String> words = new HashSet<>();
        String joined = ((topic.getTopicName() == null ? "" : topic.getTopicName()) + " " + (topic.getKeyword() == null ? "" : topic.getKeyword()))
                .replace("#", "");
        words.add(joined.trim());
        words.addAll(tokenize(joined));
        return words;
    }

    private List<String> tokenize(String content) {
        String normalized = content.replaceAll("[^\\p{IsHan}A-Za-z0-9]", " ");
        List<String> tokens = new ArrayList<>();
        for (String part : normalized.split("\\s+")) {
            if (part.isBlank()) {
                continue;
            }
            if (part.matches("[A-Za-z0-9]{2,}")) {
                tokens.add(part.toLowerCase());
            }
            String chinese = part.replaceAll("[^\\p{IsHan}]", "");
            for (int n = 2; n <= 3; n++) {
                for (int i = 0; i + n <= chinese.length(); i++) {
                    tokens.add(chinese.substring(i, i + n));
                }
            }
        }
        return tokens;
    }

    private List<WeiboComment> findRiskComments(List<WeiboComment> comments) {
        return comments.stream()
                .filter(comment -> "负面".equals(comment.getSentimentLabel()) || matchedRiskWords(normalizeContent(comment)).size() > 0)
                .sorted(Comparator.comparingInt(this::likeCount).reversed())
                .toList();
    }

    private List<String> matchedRiskWords(String content) {
        return RISK_WORDS.stream().filter(content::contains).distinct().toList();
    }

    private List<Map<String, Object>> extractRiskWords(List<WeiboComment> comments) {
        Map<String, Integer> counts = new HashMap<>();
        for (WeiboComment comment : comments) {
            for (String word : matchedRiskWords(normalizeContent(comment))) {
                counts.merge(word, 1, Integer::sum);
            }
        }
        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .map(entry -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("word", entry.getKey());
                    item.put("count", entry.getValue());
                    return item;
                }).toList();
    }

    private String calculateRiskLevel(double negativeRate, double riskRate, int riskWordTypes, List<WeiboComment> comments, Map<String, Object> peak) {
        if (negativeRate >= 0.4 || riskRate >= 0.3 || peakNegativeRate(comments, peak) >= 0.5) {
            return "高";
        }
        if (negativeRate >= 0.2 || riskWordTypes >= 3 || riskRate >= 0.15) {
            return "中";
        }
        return "低";
    }

    private double peakNegativeRate(List<WeiboComment> comments, Map<String, Object> peak) {
        Object dateValue = peak.get("date");
        if (dateValue == null || dateValue.toString().isBlank()) {
            return 0;
        }
        List<WeiboComment> peakComments = comments.stream()
                .filter(comment -> comment.getPublishTime() != null && dateValue.toString().equals(comment.getPublishTime().toLocalDate().toString()))
                .toList();
        if (peakComments.isEmpty()) {
            return 0;
        }
        return countSentiment(peakComments, "负面") * 1.0 / peakComments.size();
    }

    private String inferStage(List<Map<String, Object>> trend) {
        if (trend.isEmpty()) {
            return "暂无数据";
        }
        if (trend.size() == 1) {
            return "萌芽期";
        }
        long last = Number.class.cast(trend.get(trend.size() - 1).get("count")).longValue();
        long prev = Number.class.cast(trend.get(trend.size() - 2).get("count")).longValue();
        long max = trend.stream().mapToLong(item -> Number.class.cast(item.get("count")).longValue()).max().orElse(0);
        if (last >= max && last > prev) {
            return "高涨期";
        }
        if (last > prev) {
            return "发酵期";
        }
        if (last < prev && last * 2 < Math.max(max, 1)) {
            return "长尾期";
        }
        return "回落期";
    }

    private String buildConclusion(Topic topic, long total, double negativeRate, String riskLevel, String stage, Map<String, Object> peak) {
        if (total == 0) {
            return "当前话题暂无可分析评论，需要先完成采集任务。";
        }
        return "话题“" + topic.getTopicName() + "”共采集到 " + total + " 条有效评论，当前处于" + stage
                + "，风险等级为" + riskLevel + "，负面占比约" + Math.round(negativeRate * 1000.0) / 10.0
                + "%，讨论峰值出现在 " + peak.get("date") + "。";
    }

    private List<Map<String, Object>> clusterOpinions(List<WeiboComment> comments, Topic topic) {
        if (comments.isEmpty()) {
            return List.of();
        }
        List<List<String>> docs = comments.stream().map(comment -> tokenize(normalizeContent(comment))).toList();
        Map<String, Integer> vocabulary = buildVocabulary(docs, topic);
        if (vocabulary.isEmpty()) {
            return List.of(singleCluster(comments, "综合讨论"));
        }
        int k = chooseClusterCount(comments.size());
        List<double[]> vectors = docs.stream().map(tokens -> tfidf(tokens, docs, vocabulary)).toList();
        int[] assignments = kmeans(vectors, k);
        List<Map<String, Object>> clusters = new ArrayList<>();
        for (int cluster = 0; cluster < k; cluster++) {
            List<Integer> indexes = new ArrayList<>();
            for (int i = 0; i < assignments.length; i++) {
                if (assignments[i] == cluster) {
                    indexes.add(i);
                }
            }
            if (indexes.isEmpty()) {
                continue;
            }
            List<WeiboComment> clusterComments = indexes.stream().map(comments::get).toList();
            List<Map<String, Object>> words = extractKeywords(clusterComments, topic, 3);
            String name = words.isEmpty() ? "综合讨论" : words.stream().map(item -> item.get("word").toString()).collect(Collectors.joining(" / "));
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", name);
            item.put("count", clusterComments.size());
            item.put("rate", rate(clusterComments.size(), comments.size()));
            item.put("keywords", words);
            item.put("representativeComments", toCommentMaps(selectRepresentativeComments(clusterComments), 3));
            clusters.add(item);
        }
        clusters.sort((a, b) -> Integer.compare(Number.class.cast(b.get("count")).intValue(), Number.class.cast(a.get("count")).intValue()));
        return clusters;
    }

    private Map<String, Integer> buildVocabulary(List<List<String>> docs, Topic topic) {
        Map<String, Integer> counts = new HashMap<>();
        Set<String> topicWords = buildTopicWords(topic);
        for (List<String> doc : docs) {
            for (String token : doc) {
                if (!STOP_WORDS.contains(token) && !topicWords.contains(token)) {
                    counts.merge(token, 1, Integer::sum);
                }
            }
        }
        List<String> words = counts.entrySet().stream()
                .filter(entry -> entry.getValue() >= 2)
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(60)
                .map(Map.Entry::getKey)
                .toList();
        Map<String, Integer> vocabulary = new LinkedHashMap<>();
        for (int i = 0; i < words.size(); i++) {
            vocabulary.put(words.get(i), i);
        }
        return vocabulary;
    }

    private int chooseClusterCount(int size) {
        if (size < 20) {
            return Math.min(2, size);
        }
        if (size <= 80) {
            return 3;
        }
        return 5;
    }

    private double[] tfidf(List<String> tokens, List<List<String>> docs, Map<String, Integer> vocabulary) {
        double[] vector = new double[vocabulary.size()];
        Map<String, Long> termCount = tokens.stream().collect(Collectors.groupingBy(token -> token, Collectors.counting()));
        for (Map.Entry<String, Integer> entry : vocabulary.entrySet()) {
            long tf = termCount.getOrDefault(entry.getKey(), 0L);
            if (tf == 0) {
                continue;
            }
            long df = docs.stream().filter(doc -> doc.contains(entry.getKey())).count();
            vector[entry.getValue()] = tf * Math.log((docs.size() + 1.0) / (df + 1.0));
        }
        return normalize(vector);
    }

    private double[] normalize(double[] vector) {
        double norm = 0;
        for (double value : vector) {
            norm += value * value;
        }
        norm = Math.sqrt(norm);
        if (norm == 0) {
            return vector;
        }
        for (int i = 0; i < vector.length; i++) {
            vector[i] = vector[i] / norm;
        }
        return vector;
    }

    private int[] kmeans(List<double[]> vectors, int k) {
        int n = vectors.size();
        int[] assignments = new int[n];
        double[][] centers = new double[k][vectors.get(0).length];
        for (int i = 0; i < k; i++) {
            centers[i] = vectors.get(Math.min(i, n - 1)).clone();
        }
        for (int round = 0; round < 8; round++) {
            for (int i = 0; i < n; i++) {
                assignments[i] = nearestCenter(vectors.get(i), centers);
            }
            double[][] next = new double[k][vectors.get(0).length];
            int[] counts = new int[k];
            for (int i = 0; i < n; i++) {
                counts[assignments[i]]++;
                for (int j = 0; j < vectors.get(i).length; j++) {
                    next[assignments[i]][j] += vectors.get(i)[j];
                }
            }
            for (int i = 0; i < k; i++) {
                if (counts[i] == 0) {
                    next[i] = centers[i];
                    continue;
                }
                for (int j = 0; j < next[i].length; j++) {
                    next[i][j] = next[i][j] / counts[i];
                }
                next[i] = normalize(next[i]);
            }
            centers = next;
        }
        return assignments;
    }

    private int nearestCenter(double[] vector, double[][] centers) {
        int best = 0;
        double bestScore = -1;
        for (int i = 0; i < centers.length; i++) {
            double score = dot(vector, centers[i]);
            if (score > bestScore) {
                bestScore = score;
                best = i;
            }
        }
        return best;
    }

    private double dot(double[] a, double[] b) {
        double sum = 0;
        for (int i = 0; i < a.length; i++) {
            sum += a[i] * b[i];
        }
        return sum;
    }

    private Map<String, Object> singleCluster(List<WeiboComment> comments, String name) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("name", name);
        item.put("count", comments.size());
        item.put("rate", 100.0);
        item.put("keywords", List.of());
        item.put("representativeComments", toCommentMaps(selectRepresentativeComments(comments), 3));
        return item;
    }

    private List<WeiboComment> selectRepresentativeComments(List<WeiboComment> comments) {
        return comments.stream()
                .sorted(Comparator.comparingInt(this::likeCount).reversed()
                        .thenComparing(comment -> normalizeContent(comment).length(), Comparator.reverseOrder()))
                .limit(8)
                .toList();
    }

    private int likeCount(WeiboComment comment) {
        return comment.getLikeCount() == null ? 0 : comment.getLikeCount();
    }

    private List<Map<String, Object>> toCommentMaps(List<WeiboComment> comments, int limit) {
        return comments.stream().limit(limit).map(comment -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", comment.getId());
            item.put("content", normalizeContent(comment));
            item.put("publishTime", comment.getPublishTime());
            item.put("sentimentLabel", comment.getSentimentLabel());
            item.put("postUrl", comment.getPostUrl());
            item.put("likeCount", likeCount(comment));
            item.put("riskWords", matchedRiskWords(normalizeContent(comment)));
            return item;
        }).toList();
    }

    private List<Map<String, Object>> buildEvidenceLinks(Topic topic, List<WeiboComment> comments) {
        List<Map<String, Object>> links = new ArrayList<>();
        if (topic.getTopicUrl() != null && !topic.getTopicUrl().isBlank()) {
            Map<String, Object> topicLink = new LinkedHashMap<>();
            topicLink.put("type", "微博话题");
            topicLink.put("title", topic.getTopicName());
            topicLink.put("url", topic.getTopicUrl());
            links.add(topicLink);
        }
        comments.stream()
                .filter(comment -> comment.getPostUrl() != null && !comment.getPostUrl().isBlank())
                .limit(8)
                .forEach(comment -> {
                    Map<String, Object> link = new LinkedHashMap<>();
                    link.put("type", "微博帖子");
                    link.put("title", normalizeContent(comment));
                    link.put("url", comment.getPostUrl());
                    links.add(link);
                });
        return links;
    }
}
