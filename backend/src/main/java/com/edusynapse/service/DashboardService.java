package com.edusynapse.service;

import com.edusynapse.dto.DashboardDto.*;
import com.edusynapse.entity.*;
import com.edusynapse.repository.*;
import com.edusynapse.security.AccessScope;
import com.edusynapse.util.AttendanceMath;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class DashboardService {
    private static final int TREND_DAYS = 14, PERFORMANCE_DAYS = 30;
    private final BranchRepository branches;
    private final StudentRepository students;
    private final FacultyRepository faculty;
    private final CourseRepository courses;
    private final AttendanceRepository attendance;
    private final AgentActivityRepository activities;
    private final AccessScope access;

    public DashboardService(BranchRepository branches, StudentRepository students, FacultyRepository faculty,
                            CourseRepository courses, AttendanceRepository attendance, AgentActivityRepository activities, AccessScope access) {
        this.access = access;
        this.branches = branches; this.students = students; this.faculty = faculty;
        this.courses = courses; this.attendance = attendance; this.activities = activities;
    }

    private static Map<Long, Long> toMap(List<Object[]> rows) {
        Map<Long, Long> m = new HashMap<>();
        for (Object[] r : rows) m.put((Long) r[0], (Long) r[1]);
        return m;
    }

    public Stats stats() {
        Long scope = access.branchId();
        List<Branch> allBranches = branches.findAll().stream().filter(b -> scope == null || scope.equals(b.getId()))
                .sorted(Comparator.comparing(Branch::getName)).toList();
        Map<Long, Long> sc = toMap(students.countByBranch()), fc = toMap(faculty.countByBranch());
        LocalDate today = LocalDate.now();

        List<BranchDistribution> distribution = allBranches.stream()
                .map(b -> new BranchDistribution(b.getId(), b.getName(), b.getCode(), sc.getOrDefault(b.getId(), 0L), fc.getOrDefault(b.getId(), 0L))).toList();

        // Attendance trend (last 14 days, days without records are omitted)
        LocalDate trendFrom = today.minusDays(TREND_DAYS - 1L);
        List<Attendance> trendRecs = attendance.search(null, scope, trendFrom, today);
        Map<LocalDate, List<Attendance>> byDay = trendRecs.stream().collect(Collectors.groupingBy(Attendance::getAttendanceDate, TreeMap::new, Collectors.toList()));
        List<DailyAttendance> trend = new ArrayList<>();
        byDay.forEach((d, l) -> {
            long p = cnt(l, AttendanceStatus.PRESENT), lt = cnt(l, AttendanceStatus.LATE), a = cnt(l, AttendanceStatus.ABSENT), x = cnt(l, AttendanceStatus.EXCUSED);
            trend.add(new DailyAttendance(d, p, lt, a, x, AttendanceMath.percentage(p, lt, a)));
        });
        AttendanceOverview overview = new AttendanceOverview(AttendanceMath.percentage(trendRecs),
                cnt(trendRecs, AttendanceStatus.PRESENT), cnt(trendRecs, AttendanceStatus.LATE),
                cnt(trendRecs, AttendanceStatus.ABSENT), cnt(trendRecs, AttendanceStatus.EXCUSED), trend);

        // Branch performance (last 30 days attendance + capacity utilisation)
        Map<Long, List<Attendance>> perBranch = attendance.search(null, scope, today.minusDays(PERFORMANCE_DAYS - 1L), today).stream()
                .collect(Collectors.groupingBy(a -> a.getStudent().getBranch().getId()));
        List<BranchPerformance> performance = allBranches.stream().map(b -> {
            long n = sc.getOrDefault(b.getId(), 0L);
            double util = b.getCapacity() == 0 ? 0 : Math.round(n * 1000.0 / b.getCapacity()) / 10.0;
            return new BranchPerformance(b.getId(), b.getName(), n, b.getCapacity(), util,
                    AttendanceMath.percentage(perBranch.getOrDefault(b.getId(), List.of())));
        }).toList();

        List<AgentActivity> rawRecent = scope == null ? activities.findTop10ByOrderByCreatedAtDescIdDesc()
                : activities.findTop10ByBranchIdOrderByCreatedAtDescIdDesc(scope);
        List<ActivityItem> recent = rawRecent.stream()
                .map(a -> new ActivityItem(a.getId(), a.getAgentName(), a.getActivityType(), a.getDescription(),
                        a.getBranch() == null ? null : a.getBranch().getName(), a.getCreatedAt())).toList();

        long totalStudents = scope == null ? students.count() : sc.getOrDefault(scope, 0L);
        long totalFaculty = scope == null ? faculty.count() : fc.getOrDefault(scope, 0L);
        return new Stats(allBranches.size(), totalStudents, totalFaculty,
                courses.countByStatus(Status.ACTIVE), distribution, overview, performance, recent);
    }

    private static long cnt(List<Attendance> l, AttendanceStatus s) { return l.stream().filter(a -> a.getStatus() == s).count(); }
}
