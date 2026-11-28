package com.edusynapse.service;

import com.edusynapse.dto.AssessmentDto;
import com.edusynapse.entity.*;
import com.edusynapse.exception.BadRequestException;
import com.edusynapse.exception.ForbiddenException;
import com.edusynapse.exception.ResourceNotFoundException;
import com.edusynapse.repository.AssessmentRepository;
import com.edusynapse.repository.CourseRepository;
import com.edusynapse.repository.EnrollmentRepository;
import com.edusynapse.repository.StudentRepository;
import com.edusynapse.security.AccessScope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@Transactional
public class AssessmentService {
    private final AssessmentRepository repo;
    private final StudentRepository students;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final ActivityService activity;
    private final AccessScope access;

    public AssessmentService(AssessmentRepository repo, StudentRepository students, CourseRepository courses,
                             EnrollmentRepository enrollments, ActivityService activity, AccessScope access) {
        this.repo = repo; this.students = students; this.courses = courses; this.enrollments = enrollments;
        this.activity = activity; this.access = access;
    }

    @Transactional(readOnly = true)
    public List<AssessmentDto.Response> list(String q, Long studentId, Long branchId, AssessmentType type) {
        Long scope = access.branchId();
        if (scope != null) branchId = scope;
        return repo.search(q == null ? "" : q.trim(), studentId, branchId, type).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public AssessmentDto.Response get(Long id) { return toResponse(find(id)); }

    public AssessmentDto.Response create(AssessmentDto.Request r) {
        Assessment a = new Assessment();
        apply(a, r);
        a = repo.save(a);
        activity.log("ASSESSMENT_RECORDED", "Recorded " + a.getTitle() + " for " + a.getStudent().getName(), a.getStudent().getBranch());
        return toResponse(a);
    }

    public AssessmentDto.Response update(Long id, AssessmentDto.Request r) {
        Assessment a = find(id);
        apply(a, r);
        a = repo.save(a);
        activity.log("ASSESSMENT_UPDATED", "Updated " + a.getTitle() + " for " + a.getStudent().getName(), a.getStudent().getBranch());
        return toResponse(a);
    }

    public void delete(Long id) {
        Assessment a = find(id);
        repo.delete(a);
        activity.log("ASSESSMENT_DELETED", "Deleted " + a.getTitle() + " for " + a.getStudent().getName(), a.getStudent().getBranch());
    }

    private Assessment find(Long id) {
        Assessment a = repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Assessment " + id + " not found"));
        access.requireVisible(a.getStudent().getBranch().getId());
        return a;
    }

    private void apply(Assessment a, AssessmentDto.Request r) {
        Student s = students.findById(r.studentId()).orElseThrow(() -> new BadRequestException("Selected student does not exist"));
        Long scope = access.branchId();
        if (scope != null && !scope.equals(s.getBranch().getId())) throw new ForbiddenException("You can only record assessments for students of your own branch");
        if (r.score().compareTo(r.maxScore()) > 0) throw new BadRequestException("Score cannot exceed the maximum score");
        Course c;
        if (r.courseId() != null) c = courses.findById(r.courseId()).orElseThrow(() -> new BadRequestException("Selected course does not exist"));
        else c = enrollments.findByStudentIdAndStatus(s.getId(), EnrollmentStatus.ACTIVE).stream().findFirst().map(Enrollment::getCourse)
                .orElseThrow(() -> new BadRequestException("This student has no active course. Assign a course to the student first."));
        a.setStudent(s); a.setCourse(c); a.setTitle(r.title().trim()); a.setAssessmentType(r.assessmentType());
        a.setMaxScore(r.maxScore()); a.setScore(r.score()); a.setAssessedOn(r.assessedOn());
    }

    private AssessmentDto.Response toResponse(Assessment a) {
        Student s = a.getStudent();
        double pct = a.getScore() == null ? 0 : a.getScore().multiply(BigDecimal.valueOf(100)).divide(a.getMaxScore(), 1, RoundingMode.HALF_UP).doubleValue();
        return new AssessmentDto.Response(a.getId(), s.getId(), s.getName(), s.getEnrollmentNo(), s.getBranch().getId(), s.getBranch().getName(),
                a.getCourse().getId(), a.getCourse().getName(), a.getTitle(), a.getAssessmentType(), a.getMaxScore(), a.getScore(), pct, a.getAssessedOn());
    }
}
