package com.hopebridge.service.communication;

import com.hopebridge.database.Database;
import com.hopebridge.model.communication.Notification;
import com.hopebridge.model.communication.strategy.CommunicationStrategy;
import com.hopebridge.model.communication.strategy.EmailStrategy;
import com.hopebridge.model.communication.strategy.SmsStrategy;
import com.hopebridge.model.communication.strategy.SocialMediaStrategy;
import com.hopebridge.model.core.CommunicationChannel;
import com.hopebridge.model.core.Role;
import com.hopebridge.model.core.User;
import com.hopebridge.shared.DateTimeUtil;
import com.hopebridge.shared.NotificationSender;
import com.hopebridge.shared.UserGateway;
import com.hopebridge.shared.ValidationUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

public class CommunicationService implements NotificationSender {
    private final Connection connection;
    private final UserGateway userGateway;
    private final Map<CommunicationChannel, CommunicationStrategy> strategies = new EnumMap<>(CommunicationChannel.class);

    public CommunicationService(UserGateway userGateway) {
        ValidationUtil.requireNotNull(userGateway, "User gateway");
        this.userGateway = userGateway;
        this.connection = Database.getInstance().getConnection();
        addStrategy(new EmailStrategy());
        addStrategy(new SmsStrategy());
        addStrategy(new SocialMediaStrategy());
    }

    private void addStrategy(CommunicationStrategy strategy) {
        strategies.put(strategy.getChannel(), strategy);
    }

    public CommunicationStrategy strategyFor(User recipient) {
        CommunicationChannel channel = recipient.getPreferredChannel() == null
                ? CommunicationChannel.EMAIL
                : recipient.getPreferredChannel();
        return strategies.get(channel);
    }

    public Notification send(User recipient, String subject, String body) {
        ValidationUtil.requireNotNull(recipient, "Recipient");
        String cleanSubject = ValidationUtil.requireNotBlank(subject, "Subject").trim();
        String cleanBody = ValidationUtil.requireNotBlank(body, "Message").trim();
        Notification notification = strategyFor(recipient).deliver(recipient, cleanSubject, cleanBody);
        notification.setCreatedAt(LocalDateTime.now());
        insert(notification);
        return notification;
    }

    @Override
    public void sendToUser(int userId, String subject, String body) {
        userGateway.findById(userId)
                .filter(User::isActive)
                .ifPresent(user -> send(user, subject, body));
    }

    @Override
    public void sendToUsers(List<Integer> userIds, String subject, String body) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        sendAll(userGateway.findActiveByIds(new LinkedHashSet<>(userIds)), subject, body);
    }

    @Override
    public void sendToRole(Role role, String subject, String body) {
        ValidationUtil.requireNotNull(role, "Role");
        sendAll(userGateway.findActiveByRole(role), subject, body);
    }

    @Override
    public void sendToAllUsers(String subject, String body) {
        sendAll(userGateway.findAllActiveUsers(), subject, body);
    }

    public int broadcast(Role role, String subject, String body) {
        ValidationUtil.requireNotBlank(subject, "Subject");
        ValidationUtil.requireNotBlank(body, "Message");
        List<User> recipients = role == null ? userGateway.findAllActiveUsers() : userGateway.findActiveByRole(role);
        return sendAll(recipients, subject, body);
    }

    private int sendAll(List<User> recipients, String subject, String body) {
        for (User recipient : recipients) {
            send(recipient, subject, body);
        }
        return recipients.size();
    }

    public List<Notification> listInbox(int userId) {
        String sql = "SELECT id, user_id, channel, subject, body, is_read, created_at FROM notifications"
                + " WHERE user_id = ? ORDER BY created_at DESC, id DESC";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (ResultSet rs = statement.executeQuery()) {
                List<Notification> notifications = new ArrayList<>();
                while (rs.next()) {
                    notifications.add(mapRow(rs));
                }
                return notifications;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to load the inbox", ex);
        }
    }

    public int countUnread(int userId) {
        String sql = "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = 0";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to count unread messages", ex);
        }
    }

    public void markAsRead(int notificationId, int userId) {
        String sql = "UPDATE notifications SET is_read = 1 WHERE id = ? AND user_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, notificationId);
            statement.setInt(2, userId);
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to mark the message as read", ex);
        }
    }

    public void markAllAsRead(int userId) {
        String sql = "UPDATE notifications SET is_read = 1 WHERE user_id = ? AND is_read = 0";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to mark messages as read", ex);
        }
    }

    private void insert(Notification notification) {
        String sql = "INSERT INTO notifications (user_id, channel, subject, body, is_read, created_at)"
                + " VALUES (?, ?, ?, ?, 0, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, notification.getUserId());
            statement.setString(2, notification.getChannel().name());
            statement.setString(3, notification.getSubject());
            statement.setString(4, notification.getBody());
            statement.setString(5, DateTimeUtil.toDatabaseValue(notification.getCreatedAt()));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    notification.setId(keys.getInt(1));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to save the message", ex);
        }
    }

    private Notification mapRow(ResultSet rs) throws SQLException {
        return new Notification(
                rs.getInt("id"),
                rs.getInt("user_id"),
                CommunicationChannel.valueOf(rs.getString("channel")),
                rs.getString("subject"),
                rs.getString("body"),
                rs.getInt("is_read") == 1,
                DateTimeUtil.dateTimeFromDatabase(rs.getString("created_at")));
    }
}
