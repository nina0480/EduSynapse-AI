package com.edusynapse.repository;

import com.edusynapse.entity.AgentActivity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AgentActivityRepository extends JpaRepository<AgentActivity, Long> {
    List<AgentActivity> findTop10ByOrderByCreatedAtDescIdDesc();
    List<AgentActivity> findTop50ByAgentNameNotOrderByCreatedAtDescIdDesc(String agentName);
    Optional<AgentActivity> findFirstByAgentNameAndActivityTypeOrderByCreatedAtDesc(String agentName, String activityType);
    List<AgentActivity> findTop10ByBranchIdOrderByCreatedAtDescIdDesc(Long branchId);
}
