package com.edusynapse.repository;

import com.edusynapse.entity.Admission;
import com.edusynapse.entity.AdmissionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface AdmissionRepository extends JpaRepository<Admission, Long> {
    @Query("select a from Admission a where (:branchId is null or a.branch.id = :branchId) "
         + "and (:courseId is null or a.course.id = :courseId) and (:status is null or a.status = :status) "
         + "and (lower(a.applicantName) like lower(concat('%', :q, '%')) or lower(coalesce(a.email, '')) like lower(concat('%', :q, '%'))) "
         + "order by a.appliedOn desc, a.id desc")
    List<Admission> search(@Param("q") String q, @Param("branchId") Long branchId, @Param("courseId") Long courseId,
                           @Param("status") AdmissionStatus status);
}
