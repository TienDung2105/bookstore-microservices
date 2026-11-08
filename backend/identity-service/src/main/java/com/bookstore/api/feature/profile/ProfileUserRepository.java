package com.bookstore.api.feature.profile;

import com.bookstore.api.domain.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Truy vấn riêng của hồ sơ: kiểm tra trùng email/SĐT với tài khoản khác. */
public interface ProfileUserRepository extends JpaRepository<UserEntity, Long> {

    @Query("select count(u) > 0 from UserEntity u where lower(u.email) = lower(:email) and u.id <> :userId")
    boolean emailUsedByOther(@Param("email") String email, @Param("userId") Long userId);

    @Query("select count(u) > 0 from UserEntity u where u.phone = :phone and u.id <> :userId")
    boolean phoneUsedByOther(@Param("phone") String phone, @Param("userId") Long userId);
}
