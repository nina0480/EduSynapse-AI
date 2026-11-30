package com.edusynapse.service;

import com.edusynapse.dto.AttendanceDto;
import com.edusynapse.entity.*;
import com.edusynapse.exception.BadRequestException;
import com.edusynapse.exception.ResourceNotFoundException;
import com.edusynapse.repository.AttendanceRepository;
import com.edusynapse.repository.StudentRepository;
import com.edusynapse.repository.UserRepository;
import com.edusynapse.security.AccessScope;
import com.edusynapse.exception.ForbiddenException;
import com.edusynapse.util.AttendanceMath;
import com.edusynapse.util.CurrentUser;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class AttendanceService {
    private static final LocalDate MIN = LocalDate.of(2000, 1, 1), MAX = LocalDate.of(2999, 12, 31);
    private final AttendanceRepository repo;
    private final StudentRepository students;
    private final UserRepository users;
    private final ActivityService activity;
    private final AccessScope access;
    private final ApplicationEventPublisher publisher;

    public AttendanceService(AttendanceRepository repo, StudentRepository students, UserRepository users, ActivityService activity, AccessScope access,
                             ApplicationEventPublisher publisher) {
        this.access = access; this.publisher = publisher;
        this.repo = repo; this.students = students; this.users = users; this.activity = activity;
    }

    @Transactional(readOnly = true)
    public List<AttendanceDto.Response> list(Long studentId, Long branchId, LocalDate from, LocalDate to) {
        return fetch(studentId, branchId, from, to).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public AttendanceDto.Summary summary(Long studentId, Long branchId, LocalDate from, LocalDate to) {
        List<Attendance> all = fetch(studentId, branchId, from, to);
        Map<Student, List<Attendance>> byStudent = all.stream().collect(Collectors.groupingBy(Attendance::getStudent, LinkedHashMap::new, Collectors.toList()));
        List<AttendanceDto.StudentSummary> rows = new ArrayList<>();
        byStudent.forEach((s, recs) -> {
            long p = count(recs, AttendanceStatus.PRESENT), l = count(recs, AttendanceStatus.LATE),
                 a = count(recs, AttendanceStatus.ABSENT), x = count(recs, AttendanceStatus.EXCUSED);
            rows.add(new AttendanceDto.StudentSummary(s.getId(), s.getName(), s.getEnrollmentNo(), s.getBranch().getName(),
                    recs.size(), p, l, a, x, AttendanceMath.percentage(p, l, a)));
        });
        rows.sort(Comparator.comparingDouble(AttendanceDto.StudentSummary::percentage));
        return new AttendanceDto.Summary(AttendanceMath.percentage(all), all.size(), rows);
    }

    /** Upserts one record per (student, date). Re-submitting a date edits existing records. */
    public List<AttendanceDto.Response> record(AttendanceDto.BulkRequest req) {
        if (req.date().isAfter(LocalDate.now())) throw new BadRequestException("Attendance cannot be recorded for a future date");
        Set<Long> seen = new HashSet<>();
        req.records().forEach(e -> { if (!seen.add(e.studentId())) throw new BadRequestException("Duplicate student in request: " + e.studentId()); });
        Map<Long, Student> found = students.findAllById(seen).stream().collect(Collectors.toMap(Student::getId, s -> s));
        if (found.size() != seen.size()) throw new BadRequestException("One or more students do not exist");
        Long scope = access.branchId();
        if (scope != null && found.values().stream().anyMatch(s -> !scope.equals(s.getBranch().getId())))
            throw new ForbiddenException("You can only record attendance for students of your own branch");
        User marker = users.findByEmailIgnoreCase(CurrentUser.email()).orElse(null);
        List<Attendance> saved = new ArrayList<>();
        for (AttendanceDto.Entry e : req.records()) {
            Attendance a = repo.findByStudentIdAndAttendanceDate(e.studentId(), req.date()).orElseGet(Attendance::new);
            a.setStudent(found.get(e.studentId())); a.setAttendanceDate(req.date()); a.setStatus(e.status());
            a.setRemarks(BranchService.blank(e.remarks())); a.setMarkedBy(marker);
            saved.add(repo.save(a));
        }
        List<AbsenceEvent.Item> absent = saved.stream().filter(a -> a.getStatus() == AttendanceStatus.ABSENT)
                .map(a -> new AbsenceEvent.Item(a.getStudent().getId(), a.getAttendanceDate())).toList();
        if (!absent.isEmpty()) publisher.publishEvent(new AbsenceEvent(absent));   // e-mails go out after this transaction commits
        Branch branch = saved.get(0).getStudent().getBranch();
        boolean singleBranch = saved.stream().allMatch(a -> a.getStudent().getBranch().getId().equals(branch.getId()));
        activity.log("ATTENDANCE_RECORDED", "Recorded attendance for " + saved.size() + " student(s) on " + req.date(), singleBranch ? branch : null);
        return saved.stream().map(this::toResponse).toList();
    }

    public void delete(Long id) {
        Attendance a = repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Attendance record " + id + " not found"));
        access.requireVisible(a.getStudent().getBranch().getId());
        repo.delete(a);
    }

    private List<Attendance> fetch(Long studentId, Long branchId, LocalDate from, LocalDate to) {
        Long scope = access.branchId();
        if (scope != null) branchId = scope;
        LocalDate f = from == null ? MIN : from, t = to == null ? MAX : to;
        if (f.isAfter(t)) throw new BadRequestException("'From' date must not be after 'To' date");
        return repo.search(studentId, branchId, f, t);
    }

    private static long count(List<Attendance> l, AttendanceStatus s) { return l.stream().filter(a -> a.getStatus() == s).count(); }

    private AttendanceDto.Response toResponse(Attendance a) {
        Student s = a.getStudent();
        return new AttendanceDto.Response(a.getId(), s.getId(), s.getName(), s.getEnrollmentNo(), s.getBranch().getId(),
                s.getBranch().getName(), a.getAttendanceDate(), a.getStatus(), a.getRemarks());
    }
}
