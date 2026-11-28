package com.edusynapse.service;

import com.edusynapse.dto.BranchDto;
import com.edusynapse.entity.Branch;
import com.edusynapse.entity.Status;
import com.edusynapse.exception.ConflictException;
import com.edusynapse.exception.ResourceNotFoundException;
import com.edusynapse.repository.BranchRepository;
import com.edusynapse.repository.FacultyRepository;
import com.edusynapse.repository.StudentRepository;
import com.edusynapse.security.AccessScope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class BranchService {
    private final BranchRepository repo;
    private final StudentRepository students;
    private final FacultyRepository faculty;
    private final ActivityService activity;
    private final AccessScope access;

    public BranchService(BranchRepository repo, StudentRepository students, FacultyRepository faculty, ActivityService activity, AccessScope access) {
        this.access = access;
        this.repo = repo; this.students = students; this.faculty = faculty; this.activity = activity;
    }

    private static Map<Long, Long> toMap(List<Object[]> rows) {
        Map<Long, Long> m = new HashMap<>();
        for (Object[] r : rows) m.put((Long) r[0], (Long) r[1]);
        return m;
    }

    @Transactional(readOnly = true)
    public List<BranchDto.Response> list(String q, Status status) {
        Map<Long, Long> sc = toMap(students.countByBranch()), fc = toMap(faculty.countByBranch());
        Long scope = access.branchId();
        return repo.search(q == null ? "" : q.trim(), status).stream()
                .filter(b -> scope == null || scope.equals(b.getId()))
                .map(b -> toResponse(b, sc.getOrDefault(b.getId(), 0L), fc.getOrDefault(b.getId(), 0L))).toList();
    }

    @Transactional(readOnly = true)
    public BranchDto.Response get(Long id) {
        access.requireVisible(id);
        Branch b = find(id);
        long sc = toMap(students.countByBranch()).getOrDefault(id, 0L);
        long fc = toMap(faculty.countByBranch()).getOrDefault(id, 0L);
        return toResponse(b, sc, fc);
    }

    public BranchDto.Response create(BranchDto.Request r) {
        if (repo.existsByCodeIgnoreCase(r.code().trim())) throw new ConflictException("Branch code already exists");
        Branch b = new Branch();
        apply(b, r);
        b = repo.save(b);
        activity.log("BRANCH_CREATED", "Added branch " + b.getName() + " (" + b.getCode() + ")", b);
        return toResponse(b, 0, 0);
    }

    public BranchDto.Response update(Long id, BranchDto.Request r) {
        Branch b = find(id);
        if (repo.existsByCodeIgnoreCaseAndIdNot(r.code().trim(), id)) throw new ConflictException("Branch code already exists");
        apply(b, r);
        b = repo.save(b);
        activity.log("BRANCH_UPDATED", "Updated branch " + b.getName(), b);
        return get(id);
    }

    public void delete(Long id) {
        Branch b = find(id);
        if (students.countByBranch().stream().anyMatch(row -> row[0].equals(id)) || faculty.countByBranch().stream().anyMatch(row -> row[0].equals(id)))
            throw new ConflictException("Cannot delete a branch that still has students or faculty. Reassign or remove them first.");
        repo.delete(b);
        repo.flush();
        activity.log("BRANCH_DELETED", "Deleted branch " + b.getName() + " (" + b.getCode() + ")", null);
    }

    Branch find(Long id) {
        return repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Branch " + id + " not found"));
    }

    private void apply(Branch b, BranchDto.Request r) {
        b.setCode(r.code().trim().toUpperCase()); b.setName(r.name().trim()); b.setCity(r.city().trim());
        b.setState(blank(r.state())); b.setAddress(blank(r.address())); b.setPhone(blank(r.phone()));
        b.setEmail(blank(r.email())); b.setManagerName(blank(r.managerName())); b.setCapacity(r.capacity());
        b.setStatus(r.status()); b.setEstablishedOn(r.establishedOn());
    }

    static String blank(String s) { return s == null || s.isBlank() ? null : s.trim(); }

    private BranchDto.Response toResponse(Branch b, long sc, long fc) {
        return new BranchDto.Response(b.getId(), b.getCode(), b.getName(), b.getCity(), b.getState(), b.getAddress(),
                b.getPhone(), b.getEmail(), b.getManagerName(), b.getCapacity(), b.getStatus(), b.getEstablishedOn(), sc, fc);
    }
}
