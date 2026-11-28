package com.edusynapse.repository;

import com.edusynapse.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    Optional<User> findFirstByRoleAndActiveTrueOrderByIdAsc(com.edusynapse.entity.Role role);
}
