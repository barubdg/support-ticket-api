package com.example.supportticket.repository;

import com.example.supportticket.entity.SupportAgent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SupportAgentRepository extends JpaRepository<SupportAgent, Long> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    Optional<SupportAgent> findByEmailIgnoreCase(String email);

    List<SupportAgent> findByActive(Boolean active);
}
