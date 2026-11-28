package com.edusynapse.controller;

import com.edusynapse.dto.AdmissionDto;
import com.edusynapse.entity.*;
import com.edusynapse.service.AdmissionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admissions")
public class AdmissionController {
    private final AdmissionService service;
    public AdmissionController(AdmissionService service) { this.service = service; }

    @GetMapping
    public List<AdmissionDto.Response> list(@RequestParam(required = false) String q, @RequestParam(required = false) Long branchId, @RequestParam(required = false) Long courseId, @RequestParam(required = false) AdmissionStatus status) { return service.list(q, branchId, courseId, status); }

    @GetMapping("/{id}")
    public AdmissionDto.Response get(@PathVariable Long id) { return service.get(id); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public AdmissionDto.Response create(@Valid @RequestBody AdmissionDto.Request r) { return service.create(r); }

    @PutMapping("/{id}")
    public AdmissionDto.Response update(@PathVariable Long id, @Valid @RequestBody AdmissionDto.Request r) { return service.update(id, r); }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { service.delete(id); }
}
