package com.parksmart.dto;

import java.math.BigDecimal;

public record TariffRequest(BigDecimal hourlyRate, BigDecimal dailyRate) {
}
