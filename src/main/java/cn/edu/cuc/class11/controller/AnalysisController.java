package cn.edu.cuc.class11.controller;

import cn.edu.cuc.class11.entity.WeiboComment;
import cn.edu.cuc.class11.entity.Topic;
import cn.edu.cuc.class11.repository.TopicRepository;
import cn.edu.cuc.class11.repository.WeiboCommentRepository;
import cn.edu.cuc.class11.service.AnalysisReportService;
import cn.edu.cuc.class11.service.CurrentUserService;
import cn.edu.cuc.class11.service.TextCleanService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.time.LocalDate;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/analysis")
@CrossOrigin(origins = "*")
public class AnalysisController {

    @Autowired
    private WeiboCommentRepository commentRepository;

    @Autowired
    private TopicRepository topicRepository;

    @Autowired
    private CurrentUserService currentUserService;

    @Autowired
    private TextCleanService textCleanService;

    @Autowired
    private AnalysisReportService analysisReportService;

    @GetMapping("/comments")
    public Map<String, Object> getComments(
            @RequestParam Long topicId,
            @RequestParam(required = false) String sentiment,
            @RequestParam(defaultValue = "false") boolean riskOnly,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpServletRequest request) {
        if (!canAccessTopic(topicId, request)) {
            Map<String, Object> empty = new HashMap<>();
            empty.put("records", List.of());
            empty.put("total", 0);
            return empty;
        }
        
        List<WeiboComment> comments;
        if (sentiment != null && !sentiment.isEmpty()) {
            comments = commentRepository.findByTopicIdAndSentimentLabel(topicId, sentiment);
        } else {
            comments = commentRepository.findByTopicId(topicId);
        }
        if (riskOnly) {
            comments = comments.stream()
                    .filter(comment -> "负面".equals(comment.getSentimentLabel()) || containsRiskWord(comment))
                    .toList();
        }
        comments = comments.stream()
                .sorted(Comparator.comparing(WeiboComment::getPublishTime, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        // 简单分页
        int total = comments.size();
        int fromIndex = (page - 1) * size;
        int toIndex = Math.min(fromIndex + size, total);
        
        List<WeiboComment> pageData = comments.subList(
            Math.max(0, fromIndex), 
            Math.max(0, toIndex)
        ).stream().peek(comment -> comment.setCleanContent(textCleanService.cleanWeiboText(comment.getCleanContent()))).toList();

        Map<String, Object> result = new HashMap<>();
        result.put("records", pageData);
        result.put("total", total);
        
        return result;
    }

    @GetMapping("/report")
    public Map<String, Object> getReport(@RequestParam Long topicId, HttpServletRequest request) {
        if (!canAccessTopic(topicId, request)) {
            Map<String, Object> empty = new HashMap<>();
            empty.put("total", 0);
            empty.put("conclusion", "无权访问该话题或话题不存在。");
            empty.put("riskLevel", "低");
            return empty;
        }
        Topic topic = topicRepository.findById(topicId).orElse(null);
        if (topic == null) {
            Map<String, Object> empty = new HashMap<>();
            empty.put("total", 0);
            empty.put("conclusion", "话题不存在。");
            empty.put("riskLevel", "低");
            return empty;
        }
        return analysisReportService.buildReport(topic, commentRepository.findByTopicId(topicId));
    }

    @GetMapping("/summary")
    public Map<String, Object> getSummary(@RequestParam Long topicId, HttpServletRequest request) {
        if (!canAccessTopic(topicId, request)) {
            Map<String, Object> empty = new HashMap<>();
            empty.put("total", 0);
            empty.put("positive", 0);
            empty.put("neutral", 0);
            empty.put("negative", 0);
            return empty;
        }
        List<WeiboComment> comments = commentRepository.findByTopicId(topicId);
        
        long total = comments.size();
        long positive = comments.stream().filter(c -> "正面".equals(c.getSentimentLabel())).count();
        long neutral = comments.stream().filter(c -> "中性".equals(c.getSentimentLabel())).count();
        long negative = comments.stream().filter(c -> "负面".equals(c.getSentimentLabel())).count();

        Map<String, Object> result = new HashMap<>();
        result.put("total", total);
        result.put("positive", positive);
        result.put("neutral", neutral);
        result.put("negative", negative);
        
        return result;
    }

    @GetMapping("/trend")
    public List<Map<String, Object>> getTrend(@RequestParam Long topicId, HttpServletRequest request) {
        if (!canAccessTopic(topicId, request)) {
            return List.of();
        }
        List<WeiboComment> comments = commentRepository.findByTopicId(topicId);
        Map<String, Long> dateCountMap = comments.stream()
                .filter(comment -> comment.getPublishTime() != null)
                .collect(Collectors.groupingBy(
                        comment -> comment.getPublishTime().toLocalDate().toString(),
                        TreeMap::new,
                        Collectors.counting()
                ));

        LocalDate startDate = topicRepository.findById(topicId)
                .map(topic -> topic.getCreateTime() != null ? topic.getCreateTime().toLocalDate() : LocalDate.now())
                .orElse(LocalDate.now());
        if (!dateCountMap.isEmpty()) {
            LocalDate firstCommentDate = LocalDate.parse(dateCountMap.keySet().iterator().next());
            if (firstCommentDate.isBefore(startDate)) {
                startDate = firstCommentDate;
            }
        }
        LocalDate today = LocalDate.now();
        for (LocalDate date = startDate; !date.isAfter(today); date = date.plusDays(1)) {
            dateCountMap.putIfAbsent(date.toString(), 0L);
        }

        return dateCountMap.entrySet().stream().map(entry -> {
            Map<String, Object> item = new HashMap<>();
            item.put("date", entry.getKey());
            item.put("count", entry.getValue());
            return item;
        }).collect(Collectors.toList());
    }

    private boolean canAccessTopic(Long topicId, HttpServletRequest request) {
        if (currentUserService.isAdmin(request)) {
            return true;
        }
        Topic topic = topicRepository.findById(topicId).orElse(null);
        return topic != null && currentUserService.getCurrentUserId(request).equals(topic.getCreateUserId());
    }

    private boolean containsRiskWord(WeiboComment comment) {
        String content = comment.getCleanContent() != null ? comment.getCleanContent() : comment.getContent();
        content = textCleanService.cleanWeiboText(content == null ? "" : content);
        String riskWords = "投诉|抵制|造假|道歉|维权|报警|退钱|退款|封杀|欺骗|失望|恶心|离谱|责任|隐瞒|事故|争议|质疑|不满|风险";
        return content.matches(".*(" + riskWords + ").*");
    }
}
