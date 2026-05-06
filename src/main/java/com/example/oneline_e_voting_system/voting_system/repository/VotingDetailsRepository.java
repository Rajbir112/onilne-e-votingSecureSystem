package com.example.oneline_e_voting_system.voting_system.repository;

import com.example.oneline_e_voting_system.voting_system.model.VotingDetails;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VotingDetailsRepository extends JpaRepository<VotingDetails, Long> {

    boolean existsByVoterHash(String voterHash);

    /** Get last vote for hash chaining */
    Optional<VotingDetails> findTopByOrderByVoteIdDesc();

    /** Get all votes in order for chain verification and counting */
    List<VotingDetails> findAllByOrderByVoteIdAsc();
}
