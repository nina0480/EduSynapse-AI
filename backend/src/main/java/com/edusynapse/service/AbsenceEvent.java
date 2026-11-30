package com.edusynapse.service;

import java.time.LocalDate;
import java.util.List;

/** Published by AttendanceService after absences are saved; handled after the database transaction commits. */
public record AbsenceEvent(List<Item> items) {
    public record Item(Long studentId, LocalDate date) {}
}
