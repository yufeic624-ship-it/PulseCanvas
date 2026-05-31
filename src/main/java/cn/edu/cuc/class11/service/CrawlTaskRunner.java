package cn.edu.cuc.class11.service;

import cn.edu.cuc.class11.entity.CrawlTask;
import cn.edu.cuc.class11.entity.Topic;
import cn.edu.cuc.class11.repository.CrawlTaskRepository;
import cn.edu.cuc.class11.repository.TopicRepository;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class CrawlTaskRunner {

    private final CrawlTaskRepository taskRepository;
    private final TopicRepository topicRepository;
    private final WeiboCrawlService weiboCrawlService;

    public CrawlTaskRunner(CrawlTaskRepository taskRepository, TopicRepository topicRepository, WeiboCrawlService weiboCrawlService) {
        this.taskRepository = taskRepository;
        this.topicRepository = topicRepository;
        this.weiboCrawlService = weiboCrawlService;
    }

    @Async
    public void runTask(Long taskId) {
        CrawlTask task = taskRepository.findById(taskId).orElse(null);
        if (task == null) {
            return;
        }
        Topic topic = topicRepository.findById(task.getTopicId()).orElse(null);
        if (topic == null) {
            task.setStatus("failed");
            task.setErrorMsg("话题不存在");
            task.setEndTime(LocalDateTime.now());
            taskRepository.save(task);
            return;
        }

        task.setStatus("running");
        task.setProgressPercent(1);
        task.setProgressMessage("任务已启动，正在准备采集");
        task.setCrawledCount(0);
        taskRepository.save(task);

        try {
            int count = weiboCrawlService.crawlTopic(topic, new WeiboCrawlService.CrawlProgressListener() {
                @Override
                public void onProgress(int percent, String message, int crawledCount) {
                    CrawlTask current = taskRepository.findById(taskId).orElse(null);
                    if (current != null && !"stopping".equals(current.getStatus()) && !"stopped".equals(current.getStatus())) {
                        current.setProgressPercent(percent);
                        current.setProgressMessage(message);
                        current.setCrawledCount(crawledCount);
                        taskRepository.save(current);
                    }
                }

                @Override
                public boolean isCancelled() {
                    return taskRepository.findById(taskId)
                            .map(current -> "stopping".equals(current.getStatus()) || "stopped".equals(current.getStatus()))
                            .orElse(true);
                }
            });
            task.setStatus("completed");
            task.setProgressPercent(100);
            task.setProgressMessage("采集完成，已抓取 " + count + " 条微博内容");
            task.setCrawledCount(count);
            task.setErrorMsg("已抓取 " + count + " 条微博内容");
        } catch (WeiboCrawlService.CrawlCancelledException ex) {
            task.setStatus("stopped");
            task.setProgressMessage("任务已停止");
            task.setErrorMsg("任务已停止");
        } catch (Exception ex) {
            task.setStatus("failed");
            task.setProgressPercent(100);
            task.setProgressMessage("采集失败：" + ex.getMessage());
            task.setErrorMsg(ex.getMessage());
        }
        if (taskRepository.existsById(taskId)) {
            task.setEndTime(LocalDateTime.now());
            taskRepository.save(task);
        }
    }
}
