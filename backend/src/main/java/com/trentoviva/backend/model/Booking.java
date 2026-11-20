package com.trentoviva.backend.model;

public class Booking {
    private Long id;
    private Long spaceId;
    private Long creatorId;
    private String startDate;
    private String endDate;
    private int totalDays;
    private double baseRentAmount;
    private double creatorFeeAmount;
    private double landlordFeeAmount;
    private double totalCreatorPaid;
    private double netLandlordPayout;
    private BookingStatus status;
    private String stripePaymentIntentId;
    private String cancellationReason;
    private String createdAt;
    private String updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getSpaceId() { return spaceId; }
    public void setSpaceId(Long spaceId) { this.spaceId = spaceId; }
    public Long getCreatorId() { return creatorId; }
    public void setCreatorId(Long creatorId) { this.creatorId = creatorId; }
    public String getStartDate() { return startDate; }
    public void setStartDate(String startDate) { this.startDate = startDate; }
    public String getEndDate() { return endDate; }
    public void setEndDate(String endDate) { this.endDate = endDate; }
    public int getTotalDays() { return totalDays; }
    public void setTotalDays(int totalDays) { this.totalDays = totalDays; }
    public double getBaseRentAmount() { return baseRentAmount; }
    public void setBaseRentAmount(double baseRentAmount) { this.baseRentAmount = baseRentAmount; }
    public double getCreatorFeeAmount() { return creatorFeeAmount; }
    public void setCreatorFeeAmount(double creatorFeeAmount) { this.creatorFeeAmount = creatorFeeAmount; }
    public double getLandlordFeeAmount() { return landlordFeeAmount; }
    public void setLandlordFeeAmount(double landlordFeeAmount) { this.landlordFeeAmount = landlordFeeAmount; }
    public double getTotalCreatorPaid() { return totalCreatorPaid; }
    public void setTotalCreatorPaid(double totalCreatorPaid) { this.totalCreatorPaid = totalCreatorPaid; }
    public double getNetLandlordPayout() { return netLandlordPayout; }
    public void setNetLandlordPayout(double netLandlordPayout) { this.netLandlordPayout = netLandlordPayout; }
    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) { this.status = status; }
    public String getStripePaymentIntentId() { return stripePaymentIntentId; }
    public void setStripePaymentIntentId(String stripePaymentIntentId) { this.stripePaymentIntentId = stripePaymentIntentId; }
    public String getCancellationReason() { return cancellationReason; }
    public void setCancellationReason(String cancellationReason) { this.cancellationReason = cancellationReason; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}
