package com.example.oneline_e_voting_system.voting_system.service;

import org.springframework.stereotype.Service;
import javax.crypto.Cipher;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.*;
import java.util.Base64;

@Service
public class CryptoService {

    /** Generate 2048-bit RSA key pair */
    public KeyPair generateKeyPair() throws NoSuchAlgorithmException {
        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(2048);
        return gen.generateKeyPair();
    }

    /** Public key → Base64 string (X509/SPKI format for Web Crypto API) */
    public String publicKeyToBase64(PublicKey key) {
        return Base64.getEncoder().encodeToString(key.getEncoded());
    }

    /** Private key → Base64 string (PKCS8 format) */
    public String privateKeyToBase64(PrivateKey key) {
        return Base64.getEncoder().encodeToString(key.getEncoded());
    }

    /** Decrypt RSA-OAEP encrypted base64 string using private key */
    public String decrypt(String encryptedBase64, String privateKeyBase64) throws Exception {
        byte[] keyBytes = Base64.getDecoder().decode(privateKeyBase64);
        PrivateKey privateKey = KeyFactory.getInstance("RSA")
                .generatePrivate(new PKCS8EncodedKeySpec(keyBytes));
        Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
        cipher.init(Cipher.DECRYPT_MODE, privateKey);
        byte[] decrypted = cipher.doFinal(Base64.getDecoder().decode(encryptedBase64));
        return new String(decrypted, StandardCharsets.UTF_8);
    }

    /** SHA-256 hex digest */
    public String sha256(String data) throws NoSuchAlgorithmException {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] hash = md.digest(data.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (byte b : hash) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    /** voter_hash = SHA256(aadhaarNumber + electionSecret) */
    public String computeVoterHash(String aadhaarNumber, String electionSecret) throws NoSuchAlgorithmException {
        return sha256(aadhaarNumber + electionSecret);
    }

    /** vote_hash = SHA256(voterHash + encryptedVote + previousHash) */
    public String computeVoteHash(String voterHash, String encryptedVote, String previousHash) throws NoSuchAlgorithmException {
        return sha256(voterHash + encryptedVote + previousHash);
    }

    /** Genesis hash — used as previousHash for the very first vote */
    public static final String GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000";
}
