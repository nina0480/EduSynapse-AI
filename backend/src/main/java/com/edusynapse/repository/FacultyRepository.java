package com.edusynapse.repository;

import com.edusynapse.entity.Faculty;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface FacultyRepository extends JpaRepository<Faculty, Long> {
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
    boolean existsByEmployeeCodeIgnoreCase(String code);
    boolean existsByEmployeeCodeIgnoreCaseAndIdNot(String code, Long id);

    @Query("select f.branch.id, count(f) from Faculty f group by f.branch.id")
    List<Object[]> countByBranch();

    @Query("select f from Faculty f where (:branchId is null or f.branch.id = :branchId) and "
         + "(lower(f.name) like lower(concat('%', :q, '%')) or lower(f.email) like lower(concat('%', :q, '%')) "
         + "or lower(f.employeeCode) like lower(concat('%', :q, '%')) or lower(coalesce(f.specialization, '')) like lower(concat('%', :q, '%'))) "
         + "order by f.name")
    List<Faculty> search(@Param("q") String q, @Param("branchId") Long branchId);
}
