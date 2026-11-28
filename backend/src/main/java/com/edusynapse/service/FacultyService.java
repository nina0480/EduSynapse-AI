package com.edusynapse.service;

import com.edusynapse.dto.FacultyDto;
import com.edusynapse.entity.Branch;
import com.edusynapse.entity.Faculty;
import com.edusynapse.exception.BadRequestException;
import com.edusynapse.exception.ConflictException;
import com.edusynapse.exception.ResourceNotFoundException;
import com.edusynapse.repository.BranchRepository;
import com.edusynapse.repository.FacultyRepository;
import com.edusynapse.security.AccessScope;
import com.edusynapse.exception.ForbiddenException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class FacultyService {
    private final FacultyRepository repo;
    private final BranchRepository branches;
    private final ActivityService activity;
    private final AccessScope access;

    public FacultyService(FacultyRepository repo, BranchRepository branches, ActivityService activity, AccessScope access) {
        this.access = access;
        this.repo = repo; this.branches = branches; this.activity = activity;
    }

    @Transactional(readOnly = true)
    public List<FacultyDto.Response> list(String q, Long branchId) {
        Long scope = access.branchId();
        if (scope != null) branchId = scope;
        return repo.search(q == null ? "" : q.trim(), branchId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public FacultyDto.Response get(Long id) { return toResponse(find(id)); }

    public FacultyDto.Response create(FacultyDto.Request r) {
        if (repo.existsByEmailIgnoreCase(r.email().trim())) throw new ConflictException("A faculty member with this email already exists");
        if (repo.existsByEmployeeCodeIgnoreCase(r.employeeCode().trim())) throw new ConflictException("Employee code already exists");
        Faculty f = new Faculty();
        apply(f, r);
        f = repo.save(f);
        activity.log("FACULTY_CREATED", "Added faculty " + f.getName(), f.getBranch());
        return toResponse(f);
    }

    public FacultyDto.Response update(Long id, FacultyDto.Request r) {
        Faculty f = find(id);
        if (repo.existsByEmailIgnoreCaseAndIdNot(r.email().trim(), id)) throw new ConflictException("A faculty member with this email already exists");
        if (repo.existsByEmployeeCodeIgnoreCaseAndIdNot(r.employeeCode().trim(), id)) throw new ConflictException("Employee code already exists");
        apply(f, r);
        f = repo.save(f);
        activity.log("FACULTY_UPDATED", "Updated faculty " + f.getName(), f.getBranch());
        return toResponse(f);
    }

    public void delete(Long id) {
        Faculty f = find(id);
        repo.delete(f);
        activity.log("FACULTY_DELETED", "Removed faculty " + f.getName(), f.getBranch());
    }

    private Faculty find(Long id) {
        Faculty f = repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Faculty " + id + " not found"));
        access.requireVisible(f.getBranch().getId());
        return f;
    }

    private void apply(Faculty f, FacultyDto.Request r) {
        Branch b = branches.findById(r.branchId()).orElseThrow(() -> new BadRequestException("Selected branch does not exist"));
        Long scope = access.branchId();
        if (scope != null && !scope.equals(b.getId())) throw new ForbiddenException("You can only manage faculty of your own branch");
        f.setEmployeeCode(r.employeeCode().trim().toUpperCase()); f.setName(r.name().trim()); f.setEmail(r.email().trim().toLowerCase());
        f.setPhone(BranchService.blank(r.phone())); f.setSpecialization(BranchService.blank(r.specialization()));
        f.setDesignation(BranchService.blank(r.designation())); f.setBranch(b); f.setJoinedOn(r.joinedOn()); f.setStatus(r.status());
    }

    private FacultyDto.Response toResponse(Faculty f) {
        return new FacultyDto.Response(f.getId(), f.getEmployeeCode(), f.getName(), f.getEmail(), f.getPhone(), f.getSpecialization(),
                f.getDesignation(), f.getBranch().getId(), f.getBranch().getName(), f.getJoinedOn(), f.getStatus());
    }
}
