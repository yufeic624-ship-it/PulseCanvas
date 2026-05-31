package cn.edu.cuc.class11.repository;

import cn.edu.cuc.class11.entity.WeiboComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface WeiboCommentRepository extends JpaRepository<WeiboComment, Long> {
    List<WeiboComment> findByTopicId(Long topicId);
    List<WeiboComment> findByTopicIdAndSentimentLabel(Long topicId, String sentimentLabel);
    Optional<WeiboComment> findByCommentId(String commentId);
}
