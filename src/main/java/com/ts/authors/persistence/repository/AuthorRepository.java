package com.ts.authors.persistence.repository;

import com.ts.authors.persistence.entity.AuthorEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthorRepository extends JpaRepository<AuthorEntity, Long> {

    Optional<AuthorEntity> findByExternalId(String externalId);

    List<AuthorEntity> findByNameContainingIgnoreCase(String name);
}
