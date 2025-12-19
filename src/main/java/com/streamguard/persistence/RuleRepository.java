package com.streamguard.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RuleRepository extends JpaRepository<RuleEntity, UUID> {
}
