package com.edusynapse.service;

import com.edusynapse.dto.CourseDto;
import com.edusynapse.entity.Course;
import com.edusynapse.entity.Status;
import com.edusynapse.exception.ResourceNotFoundException;
import com.edusynapse.exception.ConflictException;
import com.edusynapse.repository.CourseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class CourseService {
    private final CourseRepository repo;
    private final ActivityService activity;

    public CourseService(CourseRepository repo, ActivityService activity) { this.repo = repo; this.activity = activity; }

    @Transactional(readOnly = true)
    public List<CourseDto.Response> list(String q, Status status) {
        return repo.search(q == null ? "" : q.trim(), status).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public CourseDto.Response get(Long id) { return toResponse(find(id)); }

    public CourseDto.Response create(CourseDto.Request r) {
        if (repo.existsByCodeIgnoreCase(r.code().trim())) throw new ConflictException("Course code already exists");
        Course c = new Course();
        apply(c, r);
        c = repo.save(c);
        activity.log("COURSE_CREATED", "Added course " + c.getName() + " (" + c.getCode() + ")", null);
        return toResponse(c);
    }

    public CourseDto.Response update(Long id, CourseDto.Request r) {
        Course c = find(id);
        if (repo.existsByCodeIgnoreCaseAndIdNot(r.code().trim(), id)) throw new ConflictException("Course code already exists");
        apply(c, r);
        c = repo.save(c);
        activity.log("COURSE_UPDATED", "Updated course " + c.getName(), null);
        return toResponse(c);
    }

    public void delete(Long id) {
        Course c = find(id);
        repo.delete(c);
        repo.flush(); // surfaces FK violations (course has enrollments) as 409 via the global handler
        activity.log("COURSE_DELETED", "Deleted course " + c.getName() + " (" + c.getCode() + ")", null);
    }

    private Course find(Long id) { return repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Course " + id + " not found")); }

    private void apply(Course c, CourseDto.Request r) {
        c.setCode(r.code().trim().toUpperCase()); c.setName(r.name().trim()); c.setDescription(BranchService.blank(r.description()));
        c.setDurationMonths(r.durationMonths()); c.setFee(r.fee()); c.setLevel(r.level()); c.setStatus(r.status());
    }

    private CourseDto.Response toResponse(Course c) {
        return new CourseDto.Response(c.getId(), c.getCode(), c.getName(), c.getDescription(), c.getDurationMonths(), c.getFee(), c.getLevel(), c.getStatus());
    }
}
