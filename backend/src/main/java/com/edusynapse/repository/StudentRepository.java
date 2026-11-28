package com.edusynapse.repository;

import com.edusynapse.entity.EnrollmentStatus;
import com.edusynapse.entity.Student;
import com.edusynapse.entity.StudentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface StudentRepository extends JpaRepository<Student, Long> {
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
    boolean existsByEnrollmentNoIgnoreCase(String no);
    boolean existsByEnrollmentNoIgnoreCaseAndIdNot(String no, Long id);
    long countByStatus(StudentStatus status);

    @Query("select s.branch.id, count(s) from Student s group by s.branch.id")
    List<Object[]> countByBranch();

    @Query("select s from Student s where "
         + "(lower(s.name) like lower(concat('%', :q, '%')) or lower(s.email) like lower(concat('%', :q, '%')) "
         + "or lower(s.enrollmentNo) like lower(concat('%', :q, '%'))) "
         + "and (:branchId is null or s.branch.id = :branchId) "
         + "and (:status is null or s.status = :status) "
         + "and (:courseId is null or exists (select e.id from Enrollment e where e.student = s "
         + "and e.course.id = :courseId and e.status = :active)) "
         + "order by s.name")
    List<Student> search(@Param("q") String q, @Param("branchId") Long branchId,
                         @Param("status") StudentStatus status, @Param("courseId") Long courseId,
                         @Param("active") EnrollmentStatus active);
}
