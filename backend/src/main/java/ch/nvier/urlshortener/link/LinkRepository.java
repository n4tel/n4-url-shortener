package ch.nvier.urlshortener.link;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LinkRepository extends JpaRepository<Link, Long>{
    Optional<Link>findByCodeIgnoreCaseAndDeletedAtIsNull(String code);
}