package com.edusynapse.controller;

import com.edusynapse.dto.NotificationDto;
import com.edusynapse.entity.NotificationStatus;
import com.edusynapse.service.AbsenceNotificationService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/** Read-only log of absence e-mails. ADMIN sees all branches; BRANCH_MANAGER sees their own branch (enforced in the service). */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final AbsenceNotificationService service;
    public NotificationController(AbsenceNotificationService service) { this.service = service; }

    @GetMapping
    public List<NotificationDto.Response> list(@RequestParam(required = false) String q, @RequestParam(required = false) Long branchId,
                                               @RequestParam(required = false) NotificationStatus status) {
        return service.list(q, branchId, status);
    }
}
