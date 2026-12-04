package com.hopebridge.shared;

import com.hopebridge.model.donation.Donation;

import java.math.BigDecimal;
import java.util.List;

public interface DonationQueries {
    int countDonations();

    BigDecimal sumCompletedDonations();

    List<Donation> listRecentDonations(int limit);
}
