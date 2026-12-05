package com.parksmart.soap.types;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

import java.math.BigDecimal;

/** Devis renvoyé par calculatePrice (détail du calcul compris). */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "priceQuote", propOrder = {"parkingId", "parkingName", "spotType", "durationHours", "hourlyRate",
        "dailyRate", "multiplier", "fullDays", "remainingHours", "basePrice", "totalPrice", "currency", "explanation"})
public class PriceQuote {

    private long parkingId;
    private String parkingName;
    private String spotType;
    private int durationHours;
    private BigDecimal hourlyRate;
    private BigDecimal dailyRate;
    private BigDecimal multiplier;
    private int fullDays;
    private int remainingHours;
    private BigDecimal basePrice;
    private BigDecimal totalPrice;
    private String currency;
    private String explanation;

    public long getParkingId() { return parkingId; }
    public void setParkingId(long parkingId) { this.parkingId = parkingId; }
    public String getParkingName() { return parkingName; }
    public void setParkingName(String parkingName) { this.parkingName = parkingName; }
    public String getSpotType() { return spotType; }
    public void setSpotType(String spotType) { this.spotType = spotType; }
    public int getDurationHours() { return durationHours; }
    public void setDurationHours(int durationHours) { this.durationHours = durationHours; }
    public BigDecimal getHourlyRate() { return hourlyRate; }
    public void setHourlyRate(BigDecimal hourlyRate) { this.hourlyRate = hourlyRate; }
    public BigDecimal getDailyRate() { return dailyRate; }
    public void setDailyRate(BigDecimal dailyRate) { this.dailyRate = dailyRate; }
    public BigDecimal getMultiplier() { return multiplier; }
    public void setMultiplier(BigDecimal multiplier) { this.multiplier = multiplier; }
    public int getFullDays() { return fullDays; }
    public void setFullDays(int fullDays) { this.fullDays = fullDays; }
    public int getRemainingHours() { return remainingHours; }
    public void setRemainingHours(int remainingHours) { this.remainingHours = remainingHours; }
    public BigDecimal getBasePrice() { return basePrice; }
    public void setBasePrice(BigDecimal basePrice) { this.basePrice = basePrice; }
    public BigDecimal getTotalPrice() { return totalPrice; }
    public void setTotalPrice(BigDecimal totalPrice) { this.totalPrice = totalPrice; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
}
