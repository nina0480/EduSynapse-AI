package com.edusynapse.repository;

import com.edusynapse.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    Optional<Attendance> findByStudentIdAndAttendanceDate(Long studentId, LocalDate date);

    @Query("select a from Attendance a where (:studentId is null or a.student.id = :studentId) "
         + "and (:branchId is null or a.student.branch.id = :branchId) "
         + "and a.attendanceDate >= :from and a.attendanceDate <= :to "
         + "order by a.attendanceDate desc, a.student.name")
    List<Attendance> search(@Param("studentId") Long studentId, @Param("branchId") Long branchId,
                            @Param("from") LocalDate from, @Param("to") LocalDate to);
}
