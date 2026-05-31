package cn.edu.cuc.class11.repository;

import cn.edu.cuc.class11.entity.Topic;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface TopicRepository extends JpaRepository<Topic, Long> {
    List<Topic> findByCreateUserId(Long createUserId);
}
