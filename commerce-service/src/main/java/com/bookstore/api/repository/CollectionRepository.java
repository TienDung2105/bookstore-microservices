package com.bookstore.api.repository;

import com.bookstore.api.domain.entity.CollectionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CollectionRepository extends JpaRepository<CollectionEntity, Long> {

    Page<CollectionEntity> findByActiveTrue(Pageable pageable);
}
