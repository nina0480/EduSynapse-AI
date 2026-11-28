package com.edusynapse.repository;

import com.edusynapse.entity.AiRecommendation;
import com.edusynapse.entity.RecommendationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface AiRecommendationRepository extends JpaRepository<AiRecommendation, Long> {
    boolean existsByDedupeKeyAndStatus(String dedupeKey, RecommendationStatus status);
    boolean existsByDedupeKeyAndCreatedAtAfter(String dedupeKey, LocalDateTime after);
    long countByStatus(RecommendationStatus status);

    @Query("select r from AiRecommendation r where (:status is null or r.status = :status) "
         + "and (:agent is null or r.agentName = :agent) and (:type is null or r.recommendationType = :type) "
         + "order by r.createdAt desc, r.id desc")
    List<AiRecommendation> search(@Param("status") RecommendationStatus status, @Param("agent") String agent, @Param("type") String type);
}
