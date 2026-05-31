package cn.edu.cuc.class11.repository;

import cn.edu.cuc.class11.entity.CrawlTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface CrawlTaskRepository extends JpaRepository<CrawlTask, Long> {
    List<CrawlTask> findByTopicId(Long topicId);
    List<CrawlTask> findByCreateUserId(Long createUserId);
    List<CrawlTask> findByTopicIdAndCreateUserId(Long topicId, Long createUserId);
}
