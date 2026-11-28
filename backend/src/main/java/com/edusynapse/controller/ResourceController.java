package com.edusynapse.controller;

import com.edusynapse.dto.ResourceDto;
import com.edusynapse.entity.*;
import com.edusynapse.service.ResourceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/resources")
public class ResourceController {
    private final ResourceService service;
    public ResourceController(ResourceService service) { this.service = service; }

    @GetMapping
    public List<ResourceDto.Response> list(@RequestParam(required = false) String q, @RequestParam(required = false) Long branchId, @RequestParam(required = false) ResourceType type) { return service.list(q, branchId, type); }

    @GetMapping("/{id}")
    public ResourceDto.Response get(@PathVariable Long id) { return service.get(id); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public ResourceDto.Response create(@Valid @RequestBody ResourceDto.Request r) { return service.create(r); }

    @PutMapping("/{id}")
    public ResourceDto.Response update(@PathVariable Long id, @Valid @RequestBody ResourceDto.Request r) { return service.update(id, r); }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { service.delete(id); }
}
