package org.yassine.projectservice.web.dto;

public record ProjectProgressResponse(
        Long projectId,
        long totalTasks,
        long completedTasks,
        long totalMilestones,
        long achievedMilestones,
        int completionPercentage
) {
}
