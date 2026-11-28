package com.edusynapse.controller;

import com.edusynapse.dto.StudentDto;
import com.edusynapse.entity.StudentStatus;
import com.edusynapse.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/students")
public class StudentController {
    private final StudentService service;
    public StudentController(StudentService service) { this.service = service; }

    @GetMapping
    public List<StudentDto.Response> list(@RequestParam(required = false) String q, @RequestParam(required = false) Long branchId,
                                          @RequestParam(required = false) Long courseId, @RequestParam(required = false) StudentStatus status) {
        return service.list(q, branchId, courseId, status);
    }

    @GetMapping("/{id}")
    public StudentDto.Response get(@PathVariable Long id) { return service.get(id); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public StudentDto.Response create(@Valid @RequestBody StudentDto.Request r) { return service.create(r); }

    @PutMapping("/{id}")
    public StudentDto.Response update(@PathVariable Long id, @Valid @RequestBody StudentDto.Request r) { return service.update(id, r); }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { service.delete(id); }
}
