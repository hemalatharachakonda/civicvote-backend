package com.civicvote.result.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class HashUtil {

    public static final String GENESIS = "GENESIS";

    private HashUtil() {
    }

    public static String computeHash(Long electionId, long sequenceNumber, Long candidateId, String previousHash) {
        String data = electionId + "|" + sequenceNumber + "|" + candidateId + "|" + previousHash;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}