package com.bookstore.api.feature.useradmin;

import com.bookstore.api.domain.entity.UserEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AdminUserRepository extends JpaRepository<UserEntity, Long> {

    @Query("select u from UserEntity u where (:q is null or lower(u.fullName) like lower(concat('%', cast(:q as String), '%')) "
            + "or lower(u.email) like lower(concat('%', cast(:q as String), '%')) or u.phone like concat('%', cast(:q as String), '%')) "
            + "and (:role is null or u.role = cast(:role as String)) and (:active is null or u.active = :active) order by u.createdAt desc")
    Page<UserEntity> search(@Param("q") String q, @Param("role") String role, @Param("active") Boolean active, Pageable pageable);

}
