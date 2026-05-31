package cn.edu.cuc.class11.repository;

import cn.edu.cuc.class11.entity.WeiboCookie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WeiboCookieRepository extends JpaRepository<WeiboCookie, Long> {
    List<WeiboCookie> findByEnabledTrueOrderByLastUsedTimeAscIdAsc();
}
