package com.jobconnect.model;

import java.time.Instant;

/**
 * Represents a row from the otp_challenges table.
 * Stores only the HMAC-SHA256 hash of an OTP, never the plain 6-digit code.
 */
public class OtpChallenge {

    private long id;
    private long userId;
    private OtpPurpose purpose;
    private String otpHmac;
    private Instant expiresAt;
    private int attemptCount;
    private boolean invalidated;
    private Instant verifiedAt;
    private Instant createdAt;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public OtpPurpose getPurpose() {
        return purpose;
    }

    public void setPurpose(OtpPurpose purpose) {
        this.purpose = purpose;
    }

    public String getOtpHmac() {
        return otpHmac;
    }

    public void setOtpHmac(String otpHmac) {
        this.otpHmac = otpHmac;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public int getAttemptCount() {
        return attemptCount;
    }

    public void setAttemptCount(int attemptCount) {
        this.attemptCount = attemptCount;
    }

    public boolean isInvalidated() {
        return invalidated;
    }

    public void setInvalidated(boolean invalidated) {
        this.invalidated = invalidated;
    }

    public Instant getVerifiedAt() {
        return verifiedAt;
    }

    public void setVerifiedAt(Instant verifiedAt) {
        this.verifiedAt = verifiedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
