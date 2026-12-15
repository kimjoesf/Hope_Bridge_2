package com.hopebridge.service.donation;

import com.hopebridge.database.Database;
import com.hopebridge.model.donation.Payment;
import com.hopebridge.model.donation.PaymentProvider;
import com.hopebridge.model.donation.PaymentStatus;
import com.hopebridge.model.donation.adapter.PayPalAdaptee;
import com.hopebridge.model.donation.adapter.PayPalAdapter;
import com.hopebridge.model.donation.adapter.PaymentGateway;
import com.hopebridge.model.donation.adapter.StripeAdaptee;
import com.hopebridge.model.donation.adapter.StripeAdapter;
import com.hopebridge.shared.DateTimeUtil;
import com.hopebridge.shared.PaymentAdministration;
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

public class PaymentService implements PaymentAdministration {
    private final Connection connection;

    public PaymentService() {
        this.connection = Database.getInstance().getConnection();
    }

    public Payment processPayment(int donationId, BigDecimal amount, PaymentProvider provider) {
        ValidationUtil.requirePositive(donationId, "Donation id");
        ValidationUtil.requirePositive(amount, "Payment amount");
        ValidationUtil.requireNotNull(provider, "Payment provider");

        PaymentGateway gateway = createGateway(provider);
        String reference = gateway.processPayment(amount);
        boolean success = reference != null && !reference.equalsIgnoreCase("payment failed");

        Payment payment = new Payment();
        payment.setDonationId(donationId);
        payment.setProvider(provider);
        payment.setAmount(amount);
        payment.setStatus(success ? PaymentStatus.COMPLETED : PaymentStatus.FAILED);
        payment.setTransactionReference(reference);
        payment.setCreatedAt(LocalDateTime.now());
        insertPayment(payment);
        return payment;
    }

    private PaymentGateway createGateway(PaymentProvider provider) {
        return switch (provider) {
            case PAYPAL -> new PayPalAdapter(new PayPalAdaptee());
            case STRIPE -> new StripeAdapter(new StripeAdaptee());
        };
    }

    private void insertPayment(Payment payment) {
        String sql = "INSERT INTO payments (donation_id, provider, amount, status, transaction_reference, created_at)"
                + " VALUES (?,?,?,?,?,?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, payment.getDonationId());
            statement.setString(2, payment.getProvider().name());
            statement.setBigDecimal(3, payment.getAmount());
            statement.setString(4, payment.getStatus().name());
            statement.setString(5, payment.getTransactionReference());
            statement.setString(6, DateTimeUtil.toDatabaseValue(payment.getCreatedAt()));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    payment.setId(keys.getInt(1));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to save payment", ex);
        }
    }

    @Override
    public List<Payment> listPayments() {
        String sql = "SELECT * FROM payments ORDER BY created_at DESC";
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<Payment> payments = new ArrayList<>();
            while (rs.next()) {
                payments.add(mapRow(rs));
            }
            return payments;
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to load payments", ex);
        }
    }

    @Override
    public int countPayments() {
        try (PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM payments");
             ResultSet rs = statement.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to count payments", ex);
        }
    }

    @Override
    public void updatePaymentStatus(int paymentId, PaymentStatus status) {
        ValidationUtil.requirePositive(paymentId, "Payment id");
        ValidationUtil.requireNotNull(status, "Payment status");
        String sql = "UPDATE payments SET status = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setInt(2, paymentId);
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to update payment status", ex);
        }
    }

    private Payment mapRow(ResultSet rs) throws SQLException {
        Payment payment = new Payment();
        payment.setId(rs.getInt("id"));
        payment.setDonationId(rs.getInt("donation_id"));
        payment.setProvider(PaymentProvider.valueOf(rs.getString("provider")));
        payment.setAmount(rs.getBigDecimal("amount"));
        payment.setStatus(PaymentStatus.valueOf(rs.getString("status")));
        payment.setTransactionReference(rs.getString("transaction_reference"));
        payment.setCreatedAt(DateTimeUtil.dateTimeFromDatabase(rs.getString("created_at")));
        return payment;
    }
}
