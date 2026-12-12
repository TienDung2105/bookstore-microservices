package com.bookstore.api.repository;
import com.bookstore.api.domain.entity.UserEntity;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface UserRepository extends JpaRepository<UserEntity, Long> {
    long countByRoleAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(String role, Instant from, Instant to);
    Optional<UserEntity> findByEmailIgnoreCase(String email);
    Optional<UserEntity> findByPhone(String phone);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByPhone(String phone);
    long countByRoleAndActiveTrue(String role);
    long countByActiveTrue();
}

