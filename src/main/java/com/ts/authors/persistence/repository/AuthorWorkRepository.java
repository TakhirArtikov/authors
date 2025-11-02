package com.ts.authors.persistence.repository;

import com.ts.authors.persistence.entity.AuthorWorkEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthorWorkRepository extends JpaRepository<AuthorWorkEntity, Long> {

    List<AuthorWorkEntity> findByAuthor_Id(Long authorId);

    boolean existsByAuthor_IdAndExternalId(Long authorId, String externalId);
}
