package com.edusynapse.service;

import com.edusynapse.dto.StudentDto;
import com.edusynapse.entity.*;
import com.edusynapse.exception.BadRequestException;
import com.edusynapse.exception.ConflictException;
import com.edusynapse.exception.ResourceNotFoundException;
import com.edusynapse.repository.BranchRepository;
import com.edusynapse.repository.CourseRepository;
import com.edusynapse.repository.EnrollmentRepository;
import com.edusynapse.repository.StudentRepository;
import com.edusynapse.security.AccessScope;
import com.edusynapse.exception.ForbiddenException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class StudentService {
    private final StudentRepository repo;
    private final BranchRepository branches;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final ActivityService activity;
    private final AccessScope access;

    public StudentService(StudentRepository repo, BranchRepository branches, CourseRepository courses,
                          EnrollmentRepository enrollments, ActivityService activity, AccessScope access) {
        this.access = access;
        this.repo = repo; this.branches = branches; this.courses = courses; this.enrollments = enrollments; this.activity = activity;
    }

    @Transactional(readOnly = true)
    public List<StudentDto.Response> list(String q, Long branchId, Long courseId, StudentStatus status) {
        Long scope = access.branchId();
        if (scope != null) branchId = scope;
        List<Student> found = repo.search(q == null ? "" : q.trim(), branchId, status, courseId, EnrollmentStatus.ACTIVE);
        Map<Long, Enrollment> current = new HashMap<>();
        if (!found.isEmpty()) {
            enrollments.findByStudentIdInAndStatus(found.stream().map(Student::getId).toList(), EnrollmentStatus.ACTIVE)
                    .forEach(e -> current.merge(e.getStudent().getId(), e, (a, b) -> a.getEnrolledOn().isAfter(b.getEnrolledOn()) ? a : b));
        }
        return found.stream().map(s -> toResponse(s, current.get(s.getId()))).toList();
    }

    @Transactional(readOnly = true)
    public StudentDto.Response get(Long id) {
        Student s = find(id);
        return toResponse(s, enrollments.findByStudentIdAndStatus(id, EnrollmentStatus.ACTIVE).stream().findFirst().orElse(null));
    }

    public StudentDto.Response create(StudentDto.Request r) {
        if (repo.existsByEmailIgnoreCase(r.email().trim())) throw new ConflictException("A student with this email already exists");
        if (repo.existsByEnrollmentNoIgnoreCase(r.enrollmentNo().trim())) throw new ConflictException("Enrollment number already exists");
        Student s = new Student();
        apply(s, r);
        s = repo.save(s);
        assignCourse(s, r.courseId());
        activity.log("STUDENT_CREATED", "Added student " + s.getName() + " (" + s.getEnrollmentNo() + ")", s.getBranch());
        return get(s.getId());
    }

    public StudentDto.Response update(Long id, StudentDto.Request r) {
        Student s = find(id);
        if (repo.existsByEmailIgnoreCaseAndIdNot(r.email().trim(), id)) throw new ConflictException("A student with this email already exists");
        if (repo.existsByEnrollmentNoIgnoreCaseAndIdNot(r.enrollmentNo().trim(), id)) throw new ConflictException("Enrollment number already exists");
        apply(s, r);
        s = repo.save(s);
        assignCourse(s, r.courseId());
        activity.log("STUDENT_UPDATED", "Updated student " + s.getName(), s.getBranch());
        return get(id);
    }

    public void delete(Long id) {
        Student s = find(id);
        repo.delete(s); // enrollments and attendance are removed by ON DELETE CASCADE
        repo.flush();
        activity.log("STUDENT_DELETED", "Removed student " + s.getName() + " (" + s.getEnrollmentNo() + ")", s.getBranch());
    }

    private Student find(Long id) {
        Student s = repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Student " + id + " not found"));
        access.requireVisible(s.getBranch().getId());
        return s;
    }

    private void apply(Student s, StudentDto.Request r) {
        Branch b = branches.findById(r.branchId()).orElseThrow(() -> new BadRequestException("Selected branch does not exist"));
        Long scope = access.branchId();
        if (scope != null && !scope.equals(b.getId())) throw new ForbiddenException("You can only manage students of your own branch");
        s.setEnrollmentNo(r.enrollmentNo().trim().toUpperCase()); s.setName(r.name().trim()); s.setEmail(r.email().trim().toLowerCase());
        s.setPhone(BranchService.blank(r.phone())); s.setDateOfBirth(r.dateOfBirth()); s.setGender(BranchService.blank(r.gender()));
        s.setAddress(BranchService.blank(r.address())); s.setGuardianName(BranchService.blank(r.guardianName()));
        s.setGuardianPhone(BranchService.blank(r.guardianPhone())); s.setGuardianEmail(BranchService.blank(r.guardianEmail())); s.setBranch(b);
        s.setAdmissionDate(r.admissionDate() != null ? r.admissionDate() : (s.getId() == null ? LocalDate.now() : s.getAdmissionDate()));
        s.setStatus(r.status());
    }

    /** A student has at most one ACTIVE enrollment in this milestone; switching courses drops the old one. */
    private void assignCourse(Student s, Long courseId) {
        List<Enrollment> active = enrollments.findByStudentIdAndStatus(s.getId(), EnrollmentStatus.ACTIVE);
        if (courseId == null) { active.forEach(e -> e.setStatus(EnrollmentStatus.DROPPED)); return; }
        Course course = courses.findById(courseId).orElseThrow(() -> new BadRequestException("Selected course does not exist"));
        boolean already = active.stream().anyMatch(e -> e.getCourse().getId().equals(courseId));
        active.stream().filter(e -> !e.getCourse().getId().equals(courseId)).forEach(e -> e.setStatus(EnrollmentStatus.DROPPED));
        if (already) return;
        Enrollment e = enrollments.findByStudentIdAndCourseId(s.getId(), courseId).orElseGet(Enrollment::new);
        e.setStudent(s); e.setCourse(course); e.setStatus(EnrollmentStatus.ACTIVE); e.setEnrolledOn(LocalDate.now());
        enrollments.save(e);
    }

    private StudentDto.Response toResponse(Student s, Enrollment e) {
        return new StudentDto.Response(s.getId(), s.getEnrollmentNo(), s.getName(), s.getEmail(), s.getPhone(), s.getDateOfBirth(),
                s.getGender(), s.getAddress(), s.getGuardianName(), s.getGuardianPhone(), s.getGuardianEmail(), s.getBranch().getId(), s.getBranch().getName(),
                e == null ? null : e.getCourse().getId(), e == null ? null : e.getCourse().getName(), s.getAdmissionDate(), s.getStatus());
    }
}
