package com.example.oneline_e_voting_system.voting_system.service;

import com.example.oneline_e_voting_system.voting_system.model.ElectionConfig;
import com.example.oneline_e_voting_system.voting_system.model.VotingDetails;
import com.example.oneline_e_voting_system.voting_system.repository.ElectionConfigRepository;
import com.example.oneline_e_voting_system.voting_system.repository.VoterRepository;
import com.example.oneline_e_voting_system.voting_system.repository.VotingDetailsRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.security.KeyPair;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class ElectionService {

    @Autowired private ElectionConfigRepository electionConfigRepository;
    @Autowired private VotingDetailsRepository votingDetailsRepository;
    @Autowired private VoterRepository voterRepository;
    @Autowired private CryptoService cryptoService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // ─── ADMIN ─────────────────────────────────────────────────────────

    /** Setup election: generate RSA keys, save config with SETUP status */
    public Map<String, Object> setupElection(List<String> parties, String electionSecret) throws Exception {
        KeyPair keyPair = cryptoService.generateKeyPair();
        String publicKeyB64  = cryptoService.publicKeyToBase64(keyPair.getPublic());
        String privateKeyB64 = cryptoService.privateKeyToBase64(keyPair.getPrivate());

        ElectionConfig config = new ElectionConfig();
        config.setStatus("SETUP");
        config.setSelectedParties(objectMapper.writeValueAsString(parties));
        config.setElectionSecret(electionSecret);
        config.setPublicKey(publicKeyB64);
        config.setPrivateKey(privateKeyB64);
        config.setCreatedAt(LocalDateTime.now());
        electionConfigRepository.save(config);

        return Map.of("success", true, "message", "Election configured. RSA keys generated.", "publicKey", publicKeyB64);
    }

    /** Set election status to LIVE */
    public void goLive() {
        ElectionConfig config = getConfig();
        if (!"SETUP".equals(config.getStatus()))
            throw new RuntimeException("Election must be in SETUP state to go live.");
        config.setStatus("LIVE");
        electionConfigRepository.save(config);
    }

    /** Set election status to ENDED */
    public void endElection() {
        ElectionConfig config = getConfig();
        config.setStatus("ENDED");
        electionConfigRepository.save(config);
    }

    /** Decrypt all votes, count per party, verify chain integrity */
    public Map<String, Object> getResults() throws Exception {
        ElectionConfig config = getConfig();
        if (!"ENDED".equals(config.getStatus()))
            throw new RuntimeException("Election has not ended yet.");

        List<VotingDetails> votes = votingDetailsRepository.findAllByOrderByVoteIdAsc();
        Map<String, Integer> counts = new LinkedHashMap<>();
        boolean chainValid = true;
        String prevHash = CryptoService.GENESIS_HASH;

        for (VotingDetails v : votes) {
            // Decrypt vote
            try {
                String party = cryptoService.decrypt(v.getEncryptedVote(), config.getPrivateKey());
                counts.merge(party, 1, Integer::sum);
            } catch (Exception e) {
                counts.merge("DECRYPT_ERROR", 1, Integer::sum);
            }
            // Verify chain
            String expected = cryptoService.computeVoteHash(v.getVoterHash(), v.getEncryptedVote(), prevHash);
            if (!expected.equals(v.getVoteHash())) chainValid = false;
            prevHash = v.getVoteHash();
        }

        // Sort by votes descending
        List<Map<String, Object>> results = new ArrayList<>();
        counts.entrySet().stream()
              .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
              .forEach(e -> results.add(Map.of("party", e.getKey(), "votes", e.getValue())));

        return Map.of(
            "success", true,
            "totalVotes", votes.size(),
            "chainIntegrity", chainValid ? "✅ VALID" : "❌ TAMPERED",
            "results", results
        );
    }

    /** Admin status overview */
    public Map<String, Object> getAdminStatus() {
        Optional<ElectionConfig> opt = electionConfigRepository.findTopByOrderByIdDesc();
        if (opt.isEmpty()) return Map.of("status", "NO_ELECTION", "totalVotes", 0);
        ElectionConfig cfg = opt.get();
        long totalVotes = votingDetailsRepository.count();
        return Map.of(
            "status", cfg.getStatus(),
            "totalVotes", totalVotes,
            "parties", cfg.getSelectedParties()
        );
    }

    /** Reset everything to start a new election */
    public void resetElection() {
        votingDetailsRepository.deleteAll();
        electionConfigRepository.deleteAll();
    }

    // ─── VOTER ──────────────────────────────────────────────────────────

    /** Public election status for voters */
    public Map<String, Object> getVoterStatus() throws Exception {
        Optional<ElectionConfig> opt = electionConfigRepository.findTopByOrderByIdDesc();
        if (opt.isEmpty() || !"LIVE".equals(opt.get().getStatus()))
            return Map.of("isLive", false, "message", "No active election.");

        ElectionConfig cfg = opt.get();
        List<String> parties = objectMapper.readValue(cfg.getSelectedParties(), List.class);
        return Map.of("isLive", true, "parties", parties, "publicKey", cfg.getPublicKey());
    }

    /** Cast a vote — core of the secure voting pipeline */
    public Map<String, Object> castVote(String aadhaarNumber, String encryptedVote) throws Exception {
        // 1. Election must be LIVE
        ElectionConfig config = getConfig();
        if (!"LIVE".equals(config.getStatus()))
            throw new RuntimeException("Voting is not currently active.");

        // 2. Voter must be verified
        if (!voterRepository.findByAadhaarNumber(aadhaarNumber)
                .map(v -> v.getVerified() == 1).orElse(false))
            throw new RuntimeException("Voter not verified. Complete Aadhaar + OTP + Face verification first.");

        // 3. Compute voter hash (hides identity)
        String voterHash = cryptoService.computeVoterHash(aadhaarNumber, config.getElectionSecret());

        // 4. Check for duplicate vote
        if (votingDetailsRepository.existsByVoterHash(voterHash))
            throw new RuntimeException("You have already cast your vote.");

        // 5. Hash chaining — get previous vote hash
        String previousHash = votingDetailsRepository.findTopByOrderByVoteIdDesc()
                .map(VotingDetails::getVoteHash)
                .orElse(CryptoService.GENESIS_HASH);

        // 6. Compute this vote's hash
        String voteHash = cryptoService.computeVoteHash(voterHash, encryptedVote, previousHash);

        // 7. Save (INSERT only — no update/delete)
        VotingDetails vote = new VotingDetails();
        vote.setVoterHash(voterHash);
        vote.setEncryptedVote(encryptedVote);
        vote.setPreviousHash(previousHash);
        vote.setVoteHash(voteHash);
        vote.setTimestamp(LocalDateTime.now());
        votingDetailsRepository.save(vote);

        System.out.println("[Vote] Cast → voter_hash=" + voterHash.substring(0, 8) + "... vote_hash=" + voteHash.substring(0, 8) + "...");
        return Map.of("success", true, "message", "Vote cast successfully!", "voteHash", voteHash);
    }

    // ─── Helper ─────────────────────────────────────────────────────────

    private ElectionConfig getConfig() {
        return electionConfigRepository.findTopByOrderByIdDesc()
                .orElseThrow(() -> new RuntimeException("No election has been configured yet."));
    }
}
