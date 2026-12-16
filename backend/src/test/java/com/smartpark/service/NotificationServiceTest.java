package com.smartpark.service;

import com.smartpark.dto.NotificationDto;
import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;
import com.smartpark.repository.NotificationRepository;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationServiceTest {

    private static final UUID USER_A = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID USER_B = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private static Profile userA() {
        return new Profile(USER_A, UserRole.CUSTOMER, "User A", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    private static Profile userB() {
        return new Profile(USER_B, UserRole.CUSTOMER, "User B", null, null, OffsetDateTime.now(), OffsetDateTime.now());
    }

    @Test
    void createsDeduplicatesReadsAndIsolatesNotifications() throws SQLException {
        InMemoryNotifRepo repo = new InMemoryNotifRepo();
        NotificationService service = new NotificationService(repo);

        service.notifySafely(USER_A, "RESERVATION", "Confirmed", "Booking SP-1 confirmed", "reservations.html", "res-1");
        service.notifySafely(USER_A, "RESERVATION", "Confirmed", "Booking SP-1 confirmed", "reservations.html", "res-1");

        assertEquals(1, service.getUnreadCount(userA()));
        List<NotificationDto> items = service.listMyNotifications(userA(), "RESERVATION");
        assertEquals(1, items.size());

        UUID notifId = items.get(0).getId();
        assertThrows(SecurityException.class, () -> service.markAsRead(userB(), notifId));
        assertThrows(SecurityException.class, () -> service.deleteNotification(userB(), notifId));

        service.markAsRead(userA(), notifId);
        assertEquals(0, service.getUnreadCount(userA()));
        assertTrue(service.listMyNotifications(userA(), null).get(0).isRead());

        service.deleteNotification(userA(), notifId);
        assertEquals(0, service.listMyNotifications(userA(), null).size());
    }

    private static final class InMemoryNotifRepo extends NotificationRepository {
        private final Map<UUID, NotificationDto> store = new LinkedHashMap<>();
        private final Set<String> dedupe = new HashSet<>();

        InMemoryNotifRepo() { super(null); }

        @Override
        public void createIfNotDuplicate(UUID userId, String category, String title,
                                         String message, String targetUrl, String dedupeKey) {
            if (dedupeKey != null && !dedupe.add(userId + ":" + dedupeKey)) {
                return;
            }
            UUID id = UUID.randomUUID();
            store.put(id, new NotificationDto(id, userId, category, title, message, targetUrl,
                    false, null, OffsetDateTime.now()));
        }

        @Override
        public List<NotificationDto> findByUserId(UUID userId, String category) {
            List<NotificationDto> res = new ArrayList<>();
            store.values().stream()
                    .filter(n -> n.getUserId().equals(userId) && (category == null || category.equals(n.getCategory())))
                    .forEach(res::add);
            return res;
        }

        @Override
        public int countUnread(UUID userId) {
            return (int) store.values().stream().filter(n -> n.getUserId().equals(userId) && !n.isRead()).count();
        }

        @Override
        public Optional<NotificationDto> findById(UUID notificationId) {
            return Optional.ofNullable(store.get(notificationId));
        }

        @Override
        public void markAsRead(UUID notificationId) {
            NotificationDto old = store.get(notificationId);
            store.put(notificationId, new NotificationDto(old.getId(), old.getUserId(), old.getCategory(),
                    old.getTitle(), old.getMessage(), old.getTargetUrl(), true, OffsetDateTime.now(), old.getCreatedAt()));
        }

        @Override
        public boolean deleteNotification(UUID notificationId) {
            return store.remove(notificationId) != null;
        }
    }
}
