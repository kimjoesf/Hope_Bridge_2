package com.hopebridge.model.donation.decorator;
import java.math.BigDecimal;


public interface Contribution {
    BigDecimal getAmount();
    String getDescription();
}