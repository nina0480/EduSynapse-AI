package com.edusynapse.controller;

import com.edusynapse.dto.AssessmentDto;
import com.edusynapse.entity.*;
import com.edusynapse.service.AssessmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/assessments")
public class AssessmentController {
    private final AssessmentService service;
    public AssessmentController(AssessmentService service) { this.service = service; }

    @GetMapping
    public List<AssessmentDto.Response> list(@RequestParam(required = false) String q, @RequestParam(required = false) Long studentId, @RequestParam(required = false) Long branchId, @RequestParam(required = false) AssessmentType type) { return service.list(q, studentId, branchId, type); }

    @GetMapping("/{id}")
    public AssessmentDto.Response get(@PathVariable Long id) { return service.get(id); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public AssessmentDto.Response create(@Valid @RequestBody AssessmentDto.Request r) { return service.create(r); }

    @PutMapping("/{id}")
    public AssessmentDto.Response update(@PathVariable Long id, @Valid @RequestBody AssessmentDto.Request r) { return service.update(id, r); }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { service.delete(id); }
}
