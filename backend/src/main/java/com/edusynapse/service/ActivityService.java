package com.edusynapse.service;

import com.edusynapse.entity.AgentActivity;
import com.edusynapse.entity.Branch;
import com.edusynapse.repository.AgentActivityRepository;
import com.edusynapse.util.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Writes the activity feed (table agent_activities). AI agents will reuse this in later milestones. */
@Service
public class ActivityService {
    private final AgentActivityRepository repo;

    public ActivityService(AgentActivityRepository repo) { this.repo = repo; }

    @Transactional(propagation = Propagation.REQUIRED)
    public void log(String type, String message, Branch branch) {
        AgentActivity a = new AgentActivity();
        a.setAgentName("PLATFORM");
        a.setActivityType(type);
        String text = CurrentUser.email() + ": " + message;
        a.setDescription(text.length() > 500 ? text.substring(0, 500) : text);
        a.setBranch(branch);
        repo.save(a);
    }

    /** Entry written on behalf of an AI agent (shown in the AI activity feed). */
    @Transactional(propagation = Propagation.REQUIRED)
    public void logAgent(String agentName, String type, String message, Branch branch) {
        AgentActivity a = new AgentActivity();
        a.setAgentName(agentName);
        a.setActivityType(type);
        a.setDescription(message.length() > 500 ? message.substring(0, 500) : message);
        a.setBranch(branch);
        repo.save(a);
    }
}
