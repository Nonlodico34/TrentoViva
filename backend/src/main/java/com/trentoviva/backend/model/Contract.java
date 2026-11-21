package com.trentoviva.backend.model;

public class Contract {
    private Long id;
    private Long bookingId;
    private String contractText;
    private String otpCodeHash;
    private boolean acceptedByCreator;
    private String acceptedAt;
    private String creatorIpAddress;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getBookingId() { return bookingId; }
    public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
    public String getContractText() { return contractText; }
    public void setContractText(String contractText) { this.contractText = contractText; }
    public String getOtpCodeHash() { return otpCodeHash; }
    public void setOtpCodeHash(String otpCodeHash) { this.otpCodeHash = otpCodeHash; }
    public boolean isAcceptedByCreator() { return acceptedByCreator; }
    public void setAcceptedByCreator(boolean acceptedByCreator) { this.acceptedByCreator = acceptedByCreator; }
    public String getAcceptedAt() { return acceptedAt; }
    public void setAcceptedAt(String acceptedAt) { this.acceptedAt = acceptedAt; }
    public String getCreatorIpAddress() { return creatorIpAddress; }
    public void setCreatorIpAddress(String creatorIpAddress) { this.creatorIpAddress = creatorIpAddress; }
}