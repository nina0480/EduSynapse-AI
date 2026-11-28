package com.edusynapse.controller;

import com.edusynapse.dto.DashboardDto;
import com.edusynapse.service.DashboardService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final DashboardService service;
    public DashboardController(DashboardService service) { this.service = service; }

    @GetMapping("/stats")
    public DashboardDto.Stats stats() { return service.stats(); }
}
