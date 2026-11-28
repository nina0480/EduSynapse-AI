package com.edusynapse.controller;

import com.edusynapse.dto.CourseDto;
import com.edusynapse.entity.Status;
import com.edusynapse.service.CourseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/courses")
public class CourseController {
    private final CourseService service;
    public CourseController(CourseService service) { this.service = service; }

    @GetMapping
    public List<CourseDto.Response> list(@RequestParam(required = false) String q, @RequestParam(required = false) Status status) { return service.list(q, status); }

    @GetMapping("/{id}")
    public CourseDto.Response get(@PathVariable Long id) { return service.get(id); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public CourseDto.Response create(@Valid @RequestBody CourseDto.Request r) { return service.create(r); }

    @PutMapping("/{id}")
    public CourseDto.Response update(@PathVariable Long id, @Valid @RequestBody CourseDto.Request r) { return service.update(id, r); }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { service.delete(id); }
}
