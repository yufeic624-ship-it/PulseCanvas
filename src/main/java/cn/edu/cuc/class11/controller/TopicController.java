package cn.edu.cuc.class11.controller;

import cn.edu.cuc.class11.entity.Topic;
import cn.edu.cuc.class11.entity.User;
import cn.edu.cuc.class11.repository.TopicRepository;
import cn.edu.cuc.class11.repository.UserRepository;
import cn.edu.cuc.class11.service.CurrentUserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/topics")
@CrossOrigin(origins = "*")
public class TopicController {

    @Autowired
    private TopicRepository topicRepository;

    @Autowired
    private CurrentUserService currentUserService;

    @Autowired
    private UserRepository userRepository;

    @GetMapping
    public List<Map<String, Object>> getAllTopics(HttpServletRequest request) {
        List<Topic> topics;
        if (currentUserService.isAdmin(request)) {
            topics = topicRepository.findAll();
        } else {
            topics = topicRepository.findByCreateUserId(currentUserService.getCurrentUserId(request));
        }
        return topics.stream().map(this::toTopicMap).collect(Collectors.toList());
    }

    @PostMapping
    public Topic createTopic(@RequestBody Topic topic, HttpServletRequest request) {
        topic.setCreateUserId(currentUserService.getCurrentUserId(request));
        return topicRepository.save(topic);
    }

    @DeleteMapping("/{id}")
    public void deleteTopic(@PathVariable Long id, HttpServletRequest request) {
        Topic topic = topicRepository.findById(id).orElse(null);
        if (topic == null || (!currentUserService.isAdmin(request)
                && !currentUserService.getCurrentUserId(request).equals(topic.getCreateUserId()))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "话题不存在或无权访问");
        }
        topicRepository.deleteById(id);
    }

    private Map<String, Object> toTopicMap(Topic topic) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", topic.getId());
        map.put("topicName", topic.getTopicName());
        map.put("topicUrl", topic.getTopicUrl());
        map.put("keyword", topic.getKeyword());
        map.put("createUserId", topic.getCreateUserId());
        map.put("createTime", topic.getCreateTime());
        User user = userRepository.findById(topic.getCreateUserId()).orElse(null);
        map.put("creatorUsername", user != null ? user.getUsername() : "未知用户");
        map.put("creatorRole", user != null ? user.getRole() : "UNKNOWN");
        return map;
    }
}
