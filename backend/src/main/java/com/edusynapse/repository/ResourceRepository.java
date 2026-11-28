package com.edusynapse.repository;

import com.edusynapse.entity.Resource;
import com.edusynapse.entity.ResourceType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ResourceRepository extends JpaRepository<Resource, Long> {
    boolean existsByBranchIdAndResourceTypeAndNameIgnoreCase(Long branchId, ResourceType type, String name);
    boolean existsByBranchIdAndResourceTypeAndNameIgnoreCaseAndIdNot(Long branchId, ResourceType type, String name, Long id);
    Optional<Resource> findByBranchIdAndResourceTypeAndNameIgnoreCase(Long branchId, ResourceType type, String name);

    @Query("select r from Resource r where (:branchId is null or r.branch.id = :branchId) "
         + "and (:type is null or r.resourceType = :type) "
         + "and lower(r.name) like lower(concat('%', :q, '%')) order by r.branch.name, r.resourceType, r.name")
    List<Resource> search(@Param("q") String q, @Param("branchId") Long branchId, @Param("type") ResourceType type);
}
