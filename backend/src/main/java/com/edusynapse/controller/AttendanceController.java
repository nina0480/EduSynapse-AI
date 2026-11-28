package com.edusynapse.controller;

import com.edusynapse.dto.AttendanceDto;
import com.edusynapse.service.AttendanceService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {
    private final AttendanceService service;
    public AttendanceController(AttendanceService service) { this.service = service; }

    @GetMapping
    public List<AttendanceDto.Response> list(@RequestParam(required = false) Long studentId, @RequestParam(required = false) Long branchId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.list(studentId, branchId, from, to);
    }

    @GetMapping("/summary")
    public AttendanceDto.Summary summary(@RequestParam(required = false) Long studentId, @RequestParam(required = false) Long branchId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.summary(studentId, branchId, from, to);
    }

    @PostMapping("/bulk")
    public List<AttendanceDto.Response> record(@Valid @RequestBody AttendanceDto.BulkRequest req) { return service.record(req); }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { service.delete(id); }
}
