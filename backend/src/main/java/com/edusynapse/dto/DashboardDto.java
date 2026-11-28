package com.edusynapse.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class DashboardDto {
    private DashboardDto() {}
    public record BranchDistribution(Long branchId, String branchName, String code, long students, long faculty) {}
    public record DailyAttendance(LocalDate date, long present, long late, long absent, long excused, double percentage) {}
    public record AttendanceOverview(double overallPercentage, long present, long late, long absent, long excused, List<DailyAttendance> trend) {}
    public record BranchPerformance(Long branchId, String branchName, long students, int capacity, double capacityUtilization, double attendancePercentage) {}
    public record ActivityItem(Long id, String agentName, String activityType, String description, String branchName, LocalDateTime createdAt) {}
    public record Stats(long totalBranches, long totalStudents, long totalFaculty, long activeCourses,
                        List<BranchDistribution> branchDistribution, AttendanceOverview attendanceOverview,
                        List<BranchPerformance> branchPerformance, List<ActivityItem> recentActivities) {}
}
