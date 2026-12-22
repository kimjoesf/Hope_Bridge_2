package com.hopebridge.service.beneficiary;

import com.hopebridge.database.Database;
import com.hopebridge.model.beneficiary.AidDistribution;
import com.hopebridge.model.beneficiary.BeneficiaryProfile;
import com.hopebridge.model.beneficiary.BeneficiaryStatus;
import com.hopebridge.model.core.LookupItem;
import com.hopebridge.model.core.LookupType;
import com.hopebridge.model.core.Role;
import com.hopebridge.model.core.User;
import com.hopebridge.shared.BeneficiaryQueries;
import com.hopebridge.shared.DateTimeUtil;
import com.hopebridge.shared.LookupCatalog;
import com.hopebridge.shared.NotificationSender;
import com.hopebridge.shared.UserGateway;
import com.hopebridge.shared.ValidationUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Beneficiary profiles, aid distributions and status tracking.
 * Writes only to beneficiary_profiles and aid_distributions; users are read through UserGateway
 * and needs through LookupCatalog (LookupType.BENEFICIARY_NEED).
 */
public class BeneficiaryService implements BeneficiaryQueries {
    private final Connection connection;
    private final UserGateway userGateway;
    private final LookupCatalog lookupCatalog;
    private final NotificationSender notificationSender;

    public BeneficiaryService(UserGateway userGateway, LookupCatalog lookupCatalog,
                              NotificationSender notificationSender) {
        ValidationUtil.requireNotNull(userGateway, "UserGateway");
        ValidationUtil.requireNotNull(lookupCatalog, "LookupCatalog");
        ValidationUtil.requireNotNull(notificationSender, "NotificationSender");
        this.connection = Database.getInstance().getConnection();
        this.userGateway = userGateway;
        this.lookupCatalog = lookupCatalog;
        this.notificationSender = notificationSender;
    }

    // ---------------------------------------------------------------- beneficiaries and needs

    /** Active users with role BENEFICIARY, with or without a profile. */
    public List<User> listBeneficiaries() {
        return userGateway.findActiveByRole(Role.BENEFICIARY);
    }

    /** A BENEFICIARY user by id, including deactivated ones (for old records and reports). */
    public Optional<User> findBeneficiary(int userId) {
        ValidationUtil.requirePositive(userId, "Beneficiary id");
        return userGateway.findById(userId).filter(user -> user.getRole() == Role.BENEFICIARY);
    }

    /** Active needs, for the profile form. */
    public List<LookupItem> listNeeds() {
        return lookupCatalog.getActiveItems(LookupType.BENEFICIARY_NEED);
    }

    /** Name of a need, also when it has since been deactivated. */
    public String getNeedName(int needId) {
        return lookupCatalog.findById(LookupType.BENEFICIARY_NEED, needId)
                .map(LookupItem::getName)
                .orElse("Unknown need #" + needId);
    }

    // ---------------------------------------------------------------- profiles

    public Optional<BeneficiaryProfile> findProfile(int userId) {
        ValidationUtil.requirePositive(userId, "Beneficiary id");
        String sql = "SELECT * FROM beneficiary_profiles WHERE user_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(mapProfile(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to load the beneficiary profile", ex);
        }
    }

    public List<BeneficiaryProfile> listProfiles() {
        String sql = "SELECT * FROM beneficiary_profiles ORDER BY user_id";
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<BeneficiaryProfile> profiles = new ArrayList<>();
            while (rs.next()) {
                profiles.add(mapProfile(rs));
            }
            return profiles;
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to load beneficiary profiles", ex);
        }
    }

    /**
     * Creates the profile (first assessment) or updates it. The beneficiary is notified when the
     * profile is created or its status changes.
     */
    public void saveProfile(BeneficiaryProfile profile) {
        ValidationUtil.requireNotNull(profile, "Profile");
        ValidationUtil.requirePositive(profile.getUserId(), "Beneficiary");
        ValidationUtil.requireNotNull(profile.getStatus(), "Status");
        if (profile.getNeedId() <= 0) {
            throw new IllegalArgumentException("Please choose a need");
        }
        if (findBeneficiary(profile.getUserId()).isEmpty()) {
            throw new IllegalArgumentException("The selected user is not a beneficiary");
        }
        Optional<BeneficiaryProfile> existing = findProfile(profile.getUserId());
        boolean needUnchanged = existing.isPresent() && existing.get().getNeedId() == profile.getNeedId();
        if (!needUnchanged) {
            // A new choice must be an active need; an unchanged (possibly deactivated) need may stay.
            boolean active = lookupCatalog.findById(LookupType.BENEFICIARY_NEED, profile.getNeedId())
                    .map(LookupItem::isActive)
                    .orElse(false);
            if (!active) {
                throw new IllegalArgumentException("The selected need is not available");
            }
        }
        String notes = profile.getNotes() == null || profile.getNotes().isBlank() ? null : profile.getNotes().trim();

        String sql = "INSERT INTO beneficiary_profiles (user_id, need_id, status, notes) VALUES (?, ?, ?, ?)"
                + " ON CONFLICT(user_id) DO UPDATE SET need_id = excluded.need_id,"
                + " status = excluded.status, notes = excluded.notes";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, profile.getUserId());
            statement.setInt(2, profile.getNeedId());
            statement.setString(3, profile.getStatus().name());
            statement.setString(4, notes);
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to save the beneficiary profile", ex);
        }
        profile.setNotes(notes);

        if (existing.isEmpty()) {
            notifyBeneficiary(profile.getUserId(), "Your assistance profile is ready",
                    "Our team has assessed your needs (" + getNeedName(profile.getNeedId())
                            + "). Your current status is: " + profile.getStatus().getLabel() + ".");
        } else if (existing.get().getStatus() != profile.getStatus()) {
            notifyStatusChange(profile.getUserId(), profile.getStatus());
        }
    }

    public void updateStatus(int userId, BeneficiaryStatus status) {
        ValidationUtil.requireNotNull(status, "Status");
        BeneficiaryProfile profile = findProfile(userId)
                .orElseThrow(() -> new IllegalArgumentException("This beneficiary has no profile yet"));
        if (profile.getStatus() == status) {
            return;
        }
        String sql = "UPDATE beneficiary_profiles SET status = ? WHERE user_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setInt(2, userId);
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to update the beneficiary status", ex);
        }
        notifyStatusChange(userId, status);
    }

    // ---------------------------------------------------------------- aid distributions

    /**
     * Records aid for a beneficiary who has an open profile. A NEW or ASSESSED profile moves to
     * RECEIVING_AID in the same transaction. Returns the new distribution id.
     */
    public int recordAid(AidDistribution aid) {
        ValidationUtil.requireNotNull(aid, "Aid distribution");
        ValidationUtil.requirePositive(aid.getBeneficiaryId(), "Beneficiary");
        aid.setResource(ValidationUtil.requireNotBlank(aid.getResource(), "Resource"));
        ValidationUtil.requirePositive(aid.getQuantity(), "Quantity");
        if (aid.getNotes() != null) {
            aid.setNotes(aid.getNotes().isBlank() ? null : aid.getNotes().trim());
        }
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        if (aid.getDistributedAt() == null) {
            aid.setDistributedAt(now);
        } else if (aid.getDistributedAt().isAfter(now)) {
            throw new IllegalArgumentException("The distribution date cannot be in the future");
        }

        BeneficiaryProfile profile = findProfile(aid.getBeneficiaryId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Assess this beneficiary and save a profile before recording aid"));
        if (profile.getStatus() == BeneficiaryStatus.CLOSED) {
            throw new IllegalArgumentException("This beneficiary's case is closed. Reopen it before recording aid");
        }
        boolean moveToReceiving = profile.getStatus() != BeneficiaryStatus.RECEIVING_AID;

        String insert = "INSERT INTO aid_distributions (beneficiary_id, resource, quantity, notes, distributed_at)"
                + " VALUES (?, ?, ?, ?, ?)";
        int id;
        try {
            boolean previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS)) {
                    statement.setInt(1, aid.getBeneficiaryId());
                    statement.setString(2, aid.getResource());
                    statement.setBigDecimal(3, aid.getQuantity());
                    statement.setString(4, aid.getNotes());
                    statement.setString(5, DateTimeUtil.toDatabaseValue(aid.getDistributedAt()));
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Aid distribution was inserted but no id was returned");
                        }
                        id = keys.getInt(1);
                    }
                }
                if (moveToReceiving) {
                    try (PreparedStatement statement = connection.prepareStatement(
                            "UPDATE beneficiary_profiles SET status = ? WHERE user_id = ?")) {
                        statement.setString(1, BeneficiaryStatus.RECEIVING_AID.name());
                        statement.setInt(2, aid.getBeneficiaryId());
                        statement.executeUpdate();
                    }
                }
                connection.commit();
            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(previousAutoCommit);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to record the aid distribution", ex);
        }
        aid.setId(id);

        String body = "You have received " + aid.getQuantity().stripTrailingZeros().toPlainString()
                + " x " + aid.getResource() + " on " + aid.getDistributedAt().toLocalDate() + ".";
        if (moveToReceiving) {
            body += " Your status is now: " + BeneficiaryStatus.RECEIVING_AID.getLabel() + ".";
        }
        notifyBeneficiary(aid.getBeneficiaryId(), "Aid distributed to you", body);
        return id;
    }

    public List<AidDistribution> listAidByBeneficiary(int beneficiaryId) {
        ValidationUtil.requirePositive(beneficiaryId, "Beneficiary id");
        String sql = "SELECT * FROM aid_distributions WHERE beneficiary_id = ? ORDER BY distributed_at DESC, id DESC";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, beneficiaryId);
            return readAid(statement);
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to load aid distributions", ex);
        }
    }

    /** Aid distributed from the start of {@code from} to the end of {@code to}, oldest first. */
    public List<AidDistribution> listAidBetween(LocalDate from, LocalDate to) {
        ValidationUtil.requireNotNull(from, "From date");
        ValidationUtil.requireNotNull(to, "To date");
        if (to.isBefore(from)) {
            throw new IllegalArgumentException("The end date must not be before the start date");
        }
        String sql = "SELECT * FROM aid_distributions WHERE distributed_at >= ? AND distributed_at < ?"
                + " ORDER BY distributed_at, id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, DateTimeUtil.toDatabaseValue(from.atStartOfDay()));
            statement.setString(2, DateTimeUtil.toDatabaseValue(to.plusDays(1).atStartOfDay()));
            return readAid(statement);
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to load aid distributions", ex);
        }
    }

    // ---------------------------------------------------------------- BeneficiaryQueries

    /** Number of active beneficiary accounts. */
    @Override
    public int countBeneficiaries() {
        return listBeneficiaries().size();
    }

    @Override
    public int countAidDistributions() {
        try (PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM aid_distributions");
             ResultSet rs = statement.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to count aid distributions", ex);
        }
    }

    // ---------------------------------------------------------------- helpers

    private void notifyStatusChange(int userId, BeneficiaryStatus status) {
        notifyBeneficiary(userId, "Your assistance status changed",
                "Your assistance status is now: " + status.getLabel() + ".");
    }

    // The record is already saved, so a failed notification must not undo it or show an error.
    private void notifyBeneficiary(int userId, String subject, String body) {
        try {
            notificationSender.sendToUser(userId, subject, body);
        } catch (RuntimeException ex) {
            System.err.println("Could not notify beneficiary " + userId + ": " + ex.getMessage());
        }
    }

    private List<AidDistribution> readAid(PreparedStatement statement) throws SQLException {
        try (ResultSet rs = statement.executeQuery()) {
            List<AidDistribution> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapAid(rs));
            }
            return list;
        }
    }

    private BeneficiaryProfile mapProfile(ResultSet rs) throws SQLException {
        return new BeneficiaryProfile(
                rs.getInt("user_id"),
                rs.getInt("need_id"),
                BeneficiaryStatus.valueOf(rs.getString("status")),
                rs.getString("notes"));
    }

    private AidDistribution mapAid(ResultSet rs) throws SQLException {
        AidDistribution aid = new AidDistribution();
        aid.setId(rs.getInt("id"));
        aid.setBeneficiaryId(rs.getInt("beneficiary_id"));
        aid.setResource(rs.getString("resource"));
        aid.setQuantity(rs.getBigDecimal("quantity"));
        aid.setNotes(rs.getString("notes"));
        aid.setDistributedAt(DateTimeUtil.dateTimeFromDatabase(rs.getString("distributed_at")));
        return aid;
    }
}
