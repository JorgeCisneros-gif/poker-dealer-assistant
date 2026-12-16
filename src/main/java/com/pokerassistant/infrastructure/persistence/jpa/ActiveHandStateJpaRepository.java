package com.pokerassistant.infrastructure.persistence.jpa;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
public interface ActiveHandStateJpaRepository extends JpaRepository<ActiveHandStateEntity, UUID> {}
