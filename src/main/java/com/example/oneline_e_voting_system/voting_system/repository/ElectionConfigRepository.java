package com.example.oneline_e_voting_system.voting_system.repository;

import com.example.oneline_e_voting_system.voting_system.model.ElectionConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ElectionConfigRepository extends JpaRepository<ElectionConfig, Long> {

    /** Always one active config — get the latest */
    Optional<ElectionConfig> findTopByOrderByIdDesc();
}
