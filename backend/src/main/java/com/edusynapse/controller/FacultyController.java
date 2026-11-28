package com.edusynapse.controller;

import com.edusynapse.dto.FacultyDto;
import com.edusynapse.service.FacultyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/faculty")
public class FacultyController {
    private final FacultyService service;
    public FacultyController(FacultyService service) { this.service = service; }

    @GetMapping
    public List<FacultyDto.Response> list(@RequestParam(required = false) String q, @RequestParam(required = false) Long branchId) { return service.list(q, branchId); }

    @GetMapping("/{id}")
    public FacultyDto.Response get(@PathVariable Long id) { return service.get(id); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public FacultyDto.Response create(@Valid @RequestBody FacultyDto.Request r) { return service.create(r); }

    @PutMapping("/{id}")
    public FacultyDto.Response update(@PathVariable Long id, @Valid @RequestBody FacultyDto.Request r) { return service.update(id, r); }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { service.delete(id); }
}
