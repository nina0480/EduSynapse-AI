package com.edusynapse.repository;

import com.edusynapse.entity.Assessment;
import com.edusynapse.entity.AssessmentType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface AssessmentRepository extends JpaRepository<Assessment, Long> {
    @Query("select a from Assessment a where (:studentId is null or a.student.id = :studentId) "
         + "and (:branchId is null or a.student.branch.id = :branchId) "
         + "and (:type is null or a.assessmentType = :type) "
         + "and (lower(a.title) like lower(concat('%', :q, '%')) or lower(a.student.name) like lower(concat('%', :q, '%')) "
         + "or lower(a.student.enrollmentNo) like lower(concat('%', :q, '%'))) "
         + "order by a.assessedOn desc, a.id desc")
    List<Assessment> search(@Param("q") String q, @Param("studentId") Long studentId, @Param("branchId") Long branchId,
                            @Param("type") AssessmentType type);
}
