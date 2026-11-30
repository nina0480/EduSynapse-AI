package com.edusynapse.service;

import com.edusynapse.dto.NotificationDto;
import com.edusynapse.entity.AbsenceNotification;
import com.edusynapse.entity.NotificationStatus;
import com.edusynapse.entity.Student;
import com.edusynapse.repository.AbsenceNotificationRepository;
import com.edusynapse.repository.StudentRepository;
import com.edusynapse.security.AccessScope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Sends an e-mail to the guardian when a student is marked ABSENT.
 * - Runs in the background AFTER the attendance transaction commits, so a slow or broken mail server never blocks or breaks saving attendance.
 * - One e-mail per student per date: a SENT record is never repeated, even if attendance is saved again.
 * - FAILED or SKIPPED records are retried the next time that day's attendance is saved.
 */
@Service
public class AbsenceNotificationService {
    private static final Logger log = LoggerFactory.getLogger(AbsenceNotificationService.class);
    private static final int LIST_LIMIT = 500;

    private final AbsenceNotificationRepository repo;
    private final StudentRepository students;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final AccessScope access;
    private final boolean enabled;
    private final String from;
    private final int maxAgeDays;

    public AbsenceNotificationService(AbsenceNotificationRepository repo, StudentRepository students, ObjectProvider<JavaMailSender> mailSender,
                                      AccessScope access, @Value("${edusynapse.mail.enabled:false}") boolean enabled,
                                      @Value("${edusynapse.mail.from:no-reply@edusynapse.ai}") String from,
                                      @Value("${edusynapse.mail.max-age-days:3}") int maxAgeDays) {
        this.repo = repo; this.students = students; this.mailSender = mailSender; this.access = access;
        this.enabled = enabled; this.from = from; this.maxAgeDays = maxAgeDays;
        log.info("Absence e-mails: {}", enabled ? "ENABLED (sender " + from + ")" : "disabled (absences are logged as SKIPPED)");
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAbsences(AbsenceEvent event) {
        for (AbsenceEvent.Item item : event.items()) {
            try {
                process(item.studentId(), item.date());
            } catch (Exception e) {
                log.error("Absence notification failed for student {} on {}", item.studentId(), item.date(), e);
            }
        }
    }

    private void process(Long studentId, LocalDate date) {
        Student s = students.findById(studentId).orElse(null);
        if (s == null) return;
        AbsenceNotification n = repo.findByStudentIdAndAttendanceDate(studentId, date).orElseGet(AbsenceNotification::new);
        if (n.getStatus() == NotificationStatus.SENT) return;           // never e-mail the same absence twice
        n.setStudent(s);
        n.setAttendanceDate(date);
        n.setRecipient(s.getGuardianEmail());
        n.setSentAt(null);
        n.setErrorMessage(null);

        if (date.isBefore(LocalDate.now().minusDays(maxAgeDays))) {
            finish(n, NotificationStatus.SKIPPED, "Absence is older than " + maxAgeDays + " days");
        } else if (s.getGuardianEmail() == null || s.getGuardianEmail().isBlank()) {
            finish(n, NotificationStatus.SKIPPED, "No guardian email on file");
        } else if (!AbsenceEmailComposer.isValidEmail(s.getGuardianEmail())) {
            finish(n, NotificationStatus.SKIPPED, "Guardian email address is not valid");
        } else if (!enabled) {
            finish(n, NotificationStatus.SKIPPED, "Email sending is disabled (set EDUSYNAPSE_MAIL_ENABLED=true)");
        } else {
            JavaMailSender sender = mailSender.getIfAvailable();
            if (sender == null) {
                finish(n, NotificationStatus.FAILED, "Mail server is not configured");
            } else {
                try {
                    AbsenceEmailComposer.Message m = AbsenceEmailComposer.compose(s.getGuardianName(), s.getName(), s.getEnrollmentNo(),
                            s.getBranch().getName(), s.getBranch().getPhone(), date);
                    SimpleMailMessage mail = new SimpleMailMessage();
                    mail.setFrom(from);
                    mail.setTo(s.getGuardianEmail().trim());
                    mail.setSubject(m.subject());
                    mail.setText(m.body());
                    sender.send(mail);
                    n.setSentAt(LocalDateTime.now());
                    finish(n, NotificationStatus.SENT, null);
                } catch (MailException e) {
                    log.warn("Could not send absence e-mail for student {}: {}", studentId, e.getMessage());
                    finish(n, NotificationStatus.FAILED, "Mail error: " + (e.getMostSpecificCause() != null ? e.getMostSpecificCause().getMessage() : e.getMessage()));
                }
            }
        }
    }

    private void finish(AbsenceNotification n, NotificationStatus status, String error) {
        n.setStatus(status);
        n.setErrorMessage(error == null ? null : (error.length() > 250 ? error.substring(0, 250) : error));
        repo.save(n);
    }

    @Transactional(readOnly = true)
    public List<NotificationDto.Response> list(String q, Long branchId, NotificationStatus status) {
        Long scope = access.branchId();
        if (scope != null) branchId = scope;
        return repo.search(q == null ? "" : q.trim(), branchId, status).stream().limit(LIST_LIMIT).map(n -> {
            Student s = n.getStudent();
            return new NotificationDto.Response(n.getId(), s.getId(), s.getName(), s.getEnrollmentNo(), s.getBranch().getId(), s.getBranch().getName(),
                    s.getGuardianName(), n.getRecipient(), n.getAttendanceDate(), n.getStatus(), n.getErrorMessage(), n.getSentAt(), n.getCreatedAt());
        }).toList();
    }
}
