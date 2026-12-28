package com.portfolio.photo.repository;

import com.portfolio.photo.domain.Photo;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PhotoRepository extends JpaRepository<Photo, UUID> {
    Page<Photo> findByOwnerUsername(String ownerUsername, Pageable pageable);
    Optional<Photo> findByIdAndOwnerUsername(UUID id, String ownerUsername);
}
