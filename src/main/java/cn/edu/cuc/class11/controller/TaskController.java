package cn.edu.cuc.class11.controller;

import cn.edu.cuc.class11.entity.CrawlTask;
import cn.edu.cuc.class11.entity.Topic;
import cn.edu.cuc.class11.entity.User;
import cn.edu.cuc.class11.repository.CrawlTaskRepository;
import cn.edu.cuc.class11.repository.TopicRepository;
import cn.edu.cuc.class11.repository.UserRepository;
import cn.edu.cuc.class11.service.CrawlTaskRunner;
import cn.edu.cuc.class11.service.CurrentUserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/tasks")
@CrossOrigin(origins = "*")
public class TaskController {

    @Autowired
    private CrawlTaskRepository taskRepository;

    @Autowired
    private TopicRepository topicRepository;

    @Autowired
    private CurrentUserService currentUserService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CrawlTaskRunner crawlTaskRunner;

    private boolean canAccessTask(CrawlTask task, HttpServletRequest request) {
        return task != null && (currentUserService.isAdmin(request)
                || currentUserService.getCurrentUserId(request).equals(task.getCreateUserId()));
    }

    @GetMapping
    public Map<String, Object> getTasks(@RequestParam(required = false) Long topicId, HttpServletRequest request) {
        List<CrawlTask> tasks;
        boolean admin = currentUserService.isAdmin(request);
        Long userId = currentUserService.getCurrentUserId(request);
        if (topicId != null) {
            tasks = admin ? taskRepository.findByTopicId(topicId) : taskRepository.findByTopicIdAndCreateUserId(topicId, userId);
        } else {
            tasks = admin ? taskRepository.findAll() : taskRepository.findByCreateUserId(userId);
        }

        // 为每个任务添加话题名称
        List<Map<String, Object>> taskList = tasks.stream().map(task -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", task.getId());
            map.put("topicId", task.getTopicId());
            map.put("status", task.getStatus());
            map.put("errorMsg", task.getErrorMsg());
            map.put("startTime", task.getStartTime());
            map.put("endTime", task.getEndTime());
            map.put("createUserId", task.getCreateUserId());
            map.put("progressPercent", task.getProgressPercent() == null ? 0 : task.getProgressPercent());
            map.put("progressMessage", task.getProgressMessage());
            map.put("crawledCount", task.getCrawledCount() == null ? 0 : task.getCrawledCount());
            
            // 获取话题名称
            Topic topic = topicRepository.findById(task.getTopicId()).orElse(null);
            map.put("topicName", topic != null ? topic.getTopicName() : "未知话题");
            User user = userRepository.findById(task.getCreateUserId()).orElse(null);
            map.put("creatorUsername", user != null ? user.getUsername() : "未知用户");
            map.put("creatorRole", user != null ? user.getRole() : "UNKNOWN");
            
            return map;
        }).collect(Collectors.toList());

        Map<String, Object> result = new HashMap<>();
        result.put("records", taskList);
        result.put("total", taskList.size());
        
        return result;
    }

    @PostMapping
    public CrawlTask createTask(@RequestBody Map<String, Long> request, HttpServletRequest httpRequest) {
        Long topicId = request.get("topicId");
        Long userId = currentUserService.getCurrentUserId(httpRequest);
        if (topicId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "缺少话题ID");
        }
        Topic topic = topicRepository.findById(topicId).orElse(null);
        if (topic == null || (!currentUserService.isAdmin(httpRequest) && !userId.equals(topic.getCreateUserId()))) {
            CrawlTask failedTask = new CrawlTask();
            failedTask.setTopicId(topicId);
            failedTask.setCreateUserId(userId);
            failedTask.setStatus("failed");
            failedTask.setStartTime(LocalDateTime.now());
            failedTask.setEndTime(LocalDateTime.now());
            failedTask.setErrorMsg("无权访问该话题或话题不存在");
            return taskRepository.save(failedTask);
        }
        CrawlTask task = new CrawlTask();
        task.setTopicId(topicId);
        task.setCreateUserId(userId);
        task.setStatus("pending");
        task.setProgressPercent(0);
        task.setProgressMessage("任务已创建，等待后台采集");
        task.setCrawledCount(0);
        task.setStartTime(LocalDateTime.now());
        task = taskRepository.save(task);
        crawlTaskRunner.runTask(task.getId());
        return task;
    }

    @PostMapping("/{id}/retry")
    public CrawlTask retryTask(@PathVariable Long id, HttpServletRequest request) {
        CrawlTask task = taskRepository.findById(id).orElse(null);
        if (!canAccessTask(task, request)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "任务不存在或无权访问");
        }
        if (task != null) {
            task.setStatus("pending");
            task.setProgressPercent(0);
            task.setProgressMessage("任务已重新加入队列");
            task.setCrawledCount(0);
            task.setStartTime(LocalDateTime.now());
            task.setEndTime(null);
            task.setErrorMsg(null);
            task = taskRepository.save(task);
            crawlTaskRunner.runTask(task.getId());
        }
        return task;
    }

    @PostMapping("/{id}/stop")
    public CrawlTask stopTask(@PathVariable Long id, HttpServletRequest request) {
        CrawlTask task = taskRepository.findById(id).orElse(null);
        if (!canAccessTask(task, request)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "任务不存在或无权访问");
        }
        if ("pending".equals(task.getStatus()) || "running".equals(task.getStatus())) {
            task.setStatus("stopping");
            task.setProgressMessage("正在停止任务，请稍候");
            task.setErrorMsg("正在停止任务");
            task = taskRepository.save(task);
        }
        return task;
    }

    @DeleteMapping("/{id}")
    public void deleteTask(@PathVariable Long id, HttpServletRequest request) {
        CrawlTask task = taskRepository.findById(id).orElse(null);
        if (!canAccessTask(task, request)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "任务不存在或无权访问");
        }
        if ("pending".equals(task.getStatus()) || "running".equals(task.getStatus())) {
            task.setStatus("stopping");
            taskRepository.save(task);
        }
        taskRepository.deleteById(id);
    }
}
