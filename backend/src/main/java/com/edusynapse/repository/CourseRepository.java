package com.edusynapse.repository;

import com.edusynapse.entity.Course;
import com.edusynapse.entity.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface CourseRepository extends JpaRepository<Course, Long> {
    boolean existsByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
    long countByStatus(Status status);

    @Query("select c from Course c where (:status is null or c.status = :status) and "
         + "(lower(c.name) like lower(concat('%', :q, '%')) or lower(c.code) like lower(concat('%', :q, '%'))) order by c.name")
    List<Course> search(@Param("q") String q, @Param("status") Status status);
}
