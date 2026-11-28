package com.edusynapse.service;

import com.edusynapse.dto.AdmissionDto;
import com.edusynapse.entity.*;
import com.edusynapse.exception.BadRequestException;
import com.edusynapse.exception.ForbiddenException;
import com.edusynapse.exception.ResourceNotFoundException;
import com.edusynapse.repository.AdmissionRepository;
import com.edusynapse.repository.BranchRepository;
import com.edusynapse.repository.CourseRepository;
import com.edusynapse.security.AccessScope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class AdmissionService {
    private final AdmissionRepository repo;
    private final BranchRepository branches;
    private final CourseRepository courses;
    private final ActivityService activity;
    private final AccessScope access;

    public AdmissionService(AdmissionRepository repo, BranchRepository branches, CourseRepository courses, ActivityService activity, AccessScope access) {
        this.repo = repo; this.branches = branches; this.courses = courses; this.activity = activity; this.access = access;
    }

    @Transactional(readOnly = true)
    public List<AdmissionDto.Response> list(String q, Long branchId, Long courseId, AdmissionStatus status) {
        Long scope = access.branchId();
        if (scope != null) branchId = scope;
        return repo.search(q == null ? "" : q.trim(), branchId, courseId, status).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public AdmissionDto.Response get(Long id) { return toResponse(find(id)); }

    public AdmissionDto.Response create(AdmissionDto.Request r) {
        Admission a = new Admission();
        apply(a, r);
        a = repo.save(a);
        activity.log("ADMISSION_CREATED", "New application from " + a.getApplicantName() + " for " + a.getCourse().getName(), a.getBranch());
        return toResponse(a);
    }

    public AdmissionDto.Response update(Long id, AdmissionDto.Request r) {
        Admission a = find(id);
        apply(a, r);
        a = repo.save(a);
        activity.log("ADMISSION_UPDATED", "Application of " + a.getApplicantName() + " is now " + a.getStatus(), a.getBranch());
        return toResponse(a);
    }

    public void delete(Long id) {
        Admission a = find(id);
        repo.delete(a);
        activity.log("ADMISSION_DELETED", "Removed application of " + a.getApplicantName(), a.getBranch());
    }

    private Admission find(Long id) {
        Admission a = repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Admission " + id + " not found"));
        access.requireVisible(a.getBranch().getId());
        return a;
    }

    private void apply(Admission a, AdmissionDto.Request r) {
        Branch b = branches.findById(r.branchId()).orElseThrow(() -> new BadRequestException("Selected branch does not exist"));
        Long scope = access.branchId();
        if (scope != null && !scope.equals(b.getId())) throw new ForbiddenException("You can only manage admissions of your own branch");
        Course c = courses.findById(r.courseId()).orElseThrow(() -> new BadRequestException("Selected course does not exist"));
        a.setBranch(b); a.setCourse(c); a.setApplicantName(r.applicantName().trim()); a.setEmail(BranchService.blank(r.email()));
        a.setPhone(BranchService.blank(r.phone())); a.setStatus(r.status()); a.setAppliedOn(r.appliedOn());
    }

    private AdmissionDto.Response toResponse(Admission a) {
        return new AdmissionDto.Response(a.getId(), a.getBranch().getId(), a.getBranch().getName(), a.getCourse().getId(), a.getCourse().getName(),
                a.getApplicantName(), a.getEmail(), a.getPhone(), a.getStatus(), a.getAppliedOn());
    }
}
