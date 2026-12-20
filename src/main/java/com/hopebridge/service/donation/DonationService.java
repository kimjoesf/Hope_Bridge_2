package com.hopebridge.service.donation;

import com.hopebridge.database.Database;
import com.hopebridge.model.donation.Donation;
import com.hopebridge.model.donation.DonationMethod;
import com.hopebridge.model.donation.DonationStatus;
import com.hopebridge.shared.DateTimeUtil;
import com.hopebridge.shared.DonationQueries;
import com.hopebridge.shared.ValidationUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DonationService implements DonationQueries {
    private final Connection connection;

    public DonationService() {
        this.connection = Database.getInstance().getConnection();
    }

    public int createDonation(Donation donation) {
        ValidationUtil.requireNotNull(donation, "Donation");
        ValidationUtil.requirePositive(donation.getBaseAmount(), "Base amount");
        ValidationUtil.requirePositive(donation.getFinalAmount(), "Final amount");
        if (donation.getReference() == null || donation.getReference().isBlank()) {
            donation.setReference("TX-" + System.nanoTime());
        }
        // if (donation.getReceiptNumber() == null || donation.getReceiptNumber().isBlank()) {
        //     donation.setReceiptNumber("RCP-" + System.nanoTime());
        // }
        if (donation.getCreatedAt() == null) {
            donation.setCreatedAt(LocalDateTime.now());
        }
        String sql = "INSERT INTO donations (donor_id, category_id, method, base_amount, final_amount,"
                + " tax_deductible_amount, description, add_ons, item_description, check_number,"
                + " status, reference, receipt_number, created_at) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, donation.getDonorId());
            statement.setInt(2, donation.getCategoryId());
            statement.setString(3, donation.getMethod().name());
            statement.setBigDecimal(4, donation.getBaseAmount());
            statement.setBigDecimal(5, donation.getFinalAmount());
            statement.setBigDecimal(6, donation.getTaxDeductibleAmount());
            statement.setString(7, donation.getDescription());
            statement.setString(8, donation.getAddOns());
            statement.setString(9, donation.getItemDescription());
            statement.setString(10, donation.getCheckNumber());
            statement.setString(11, donation.getStatus().name());
            statement.setString(12, donation.getReference());
            statement.setString(13, donation.getReceiptNumber());
            statement.setString(14, DateTimeUtil.toDatabaseValue(donation.getCreatedAt()));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    donation.setId(id);
                    return id;
                }
            }
            throw new IllegalStateException("Donation was inserted but no id was returned");
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to save donation", ex);
        }
    }

    public List<Donation> listByDonor(int donorId) {
        ValidationUtil.requirePositive(donorId, "Donor id");
        String sql = "SELECT * FROM donations WHERE donor_id = ? ORDER BY created_at DESC";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, donorId);
            try (ResultSet rs = statement.executeQuery()) {
                List<Donation> donations = new ArrayList<>();
                while (rs.next()) {
                    donations.add(mapRow(rs));
                }
                return donations;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to load donations for donor " + donorId, ex);
        }
    }

    public Optional<Donation> findById(int donationId) {
        ValidationUtil.requirePositive(donationId, "Donation id");
        String sql = "SELECT * FROM donations WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, donationId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to load donation " + donationId, ex);
        }
    }

    public void updateStatus(int donationId, DonationStatus status) {
        ValidationUtil.requirePositive(donationId, "Donation id");
        ValidationUtil.requireNotNull(status, "Donation status");
        String sql = "UPDATE donations SET status = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setInt(2, donationId);
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to update donation status", ex);
        }
    }

    @Override
    public int countDonations() {
        try (PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM donations");
             ResultSet rs = statement.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to count donations", ex);
        }
    }

    @Override
    public BigDecimal sumCompletedDonations() {
        String sql = "SELECT COALESCE(SUM(final_amount), 0) FROM donations WHERE status = 'COMPLETED'";
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
             rs.next() ;
            return rs.getBigDecimal(1);
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to sum completed donations", ex);
        }
    }

    @Override
    public List<Donation> listRecentDonations(int limit) {
        ValidationUtil.requirePositive(limit, "Limit");
        String sql = "SELECT * FROM donations ORDER BY created_at DESC LIMIT ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, limit);
            try (ResultSet rs = statement.executeQuery()) {
                List<Donation> donations = new ArrayList<>();
                while (rs.next()) {
                    donations.add(mapRow(rs));
                }
                return donations;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to load recent donations", ex);
        }
    }

    private Donation mapRow(ResultSet rs) throws SQLException {
        Donation donation = new Donation();
        donation.setId(rs.getInt("id"));
        donation.setDonorId(rs.getInt("donor_id"));
        donation.setCategoryId(rs.getInt("category_id"));
        donation.setMethod(DonationMethod.valueOf(rs.getString("method")));
        donation.setBaseAmount(rs.getBigDecimal("base_amount"));
        donation.setFinalAmount(rs.getBigDecimal("final_amount"));
        donation.setTaxDeductibleAmount(rs.getBigDecimal("tax_deductible_amount"));
        donation.setDescription(rs.getString("description"));
        donation.setAddOns(rs.getString("add_ons"));
        donation.setItemDescription(rs.getString("item_description"));
        donation.setCheckNumber(rs.getString("check_number"));
        donation.setStatus(DonationStatus.valueOf(rs.getString("status")));
        donation.setReference(rs.getString("reference"));
        donation.setReceiptNumber(rs.getString("receipt_number"));
        donation.setCreatedAt(DateTimeUtil.dateTimeFromDatabase(rs.getString("created_at")));
        return donation;
    }
}
