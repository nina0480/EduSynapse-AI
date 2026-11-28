package com.edusynapse.controller;

import com.edusynapse.dto.BranchDto;
import com.edusynapse.entity.Status;
import com.edusynapse.service.BranchService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/branches")
public class BranchController {
    private final BranchService service;
    public BranchController(BranchService service) { this.service = service; }

    @GetMapping
    public List<BranchDto.Response> list(@RequestParam(required = false) String q, @RequestParam(required = false) Status status) { return service.list(q, status); }

    @GetMapping("/{id}")
    public BranchDto.Response get(@PathVariable Long id) { return service.get(id); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public BranchDto.Response create(@Valid @RequestBody BranchDto.Request r) { return service.create(r); }

    @PutMapping("/{id}")
    public BranchDto.Response update(@PathVariable Long id, @Valid @RequestBody BranchDto.Request r) { return service.update(id, r); }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { service.delete(id); }
}
