package com.example.oneline_e_voting_system.voting_system.repository;

import com.example.oneline_e_voting_system.voting_system.model.Voter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface VoterRepository extends JpaRepository<Voter, String> {

    Optional<Voter> findByAadhaarNumber(String aadhaarNumber);
}
