package com.edusynapse.repository;

import com.edusynapse.entity.Branch;
import com.edusynapse.entity.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface BranchRepository extends JpaRepository<Branch, Long> {
    boolean existsByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
    long countByStatus(Status status);

    @Query("select b from Branch b where (:status is null or b.status = :status) and "
         + "(lower(b.name) like lower(concat('%', :q, '%')) or lower(b.code) like lower(concat('%', :q, '%')) "
         + "or lower(b.city) like lower(concat('%', :q, '%'))) order by b.name")
    List<Branch> search(@Param("q") String q, @Param("status") Status status);
}
