package com.edusynapse.repository;

import com.edusynapse.entity.AbsenceNotification;
import com.edusynapse.entity.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AbsenceNotificationRepository extends JpaRepository<AbsenceNotification, Long> {
    Optional<AbsenceNotification> findByStudentIdAndAttendanceDate(Long studentId, LocalDate date);

    @Query("select n from AbsenceNotification n where (:branchId is null or n.student.branch.id = :branchId) "
         + "and (:status is null or n.status = :status) "
         + "and (lower(n.student.name) like lower(concat('%', :q, '%')) or lower(n.student.enrollmentNo) like lower(concat('%', :q, '%')) "
         + "or lower(coalesce(n.recipient, '')) like lower(concat('%', :q, '%'))) "
         + "order by n.createdAt desc, n.id desc")
    List<AbsenceNotification> search(@Param("q") String q, @Param("branchId") Long branchId, @Param("status") NotificationStatus status);
}
