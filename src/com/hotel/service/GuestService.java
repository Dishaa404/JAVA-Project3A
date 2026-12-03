package com.hotel.service;

import com.hotel.exception.EntityNotFoundException;
import com.hotel.exception.InvalidOperationException;
import com.hotel.model.Guest;
import com.hotel.repository.DataStore;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class GuestService {
    private final DataStore store;

    public GuestService(DataStore store) {
        this.store = store;
    }

    public Guest registerGuest(String fullName, String phone, String email,
                               String idType, String idNumber, String preferences) {
        if (fullName == null || fullName.isBlank()) {
            throw new InvalidOperationException("Guest full name is required.");
        }
        if (phone == null || phone.isBlank()) {
            throw new InvalidOperationException("Guest phone number is required.");
        }
        String id = store.nextGuestId();
        Guest guest = new Guest(id, fullName.trim(), phone.trim(),
                email != null ? email.trim() : "",
                idType != null ? idType.trim() : "ID",
                idNumber != null ? idNumber.trim() : "",
                preferences);
        store.getGuests().put(id, guest);
        return guest;
    }

    public Guest getGuest(String guestId) {
        Guest g = store.getGuests().get(guestId);
        if (g == null) {
            throw new EntityNotFoundException("Guest " + guestId + " not found.");
        }
        return g;
    }

    public List<Guest> getAllGuests() {
        return store.getGuests().values().stream()
                .sorted(Comparator.comparing(Guest::getGuestId))
                .collect(Collectors.toList());
    }

    public List<Guest> searchGuests(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return getAllGuests().stream()
                .filter(g -> g.getGuestId().toLowerCase(Locale.ROOT).contains(q)
                        || g.getFullName().toLowerCase(Locale.ROOT).contains(q)
                        || g.getPhone().toLowerCase(Locale.ROOT).contains(q)
                        || g.getEmail().toLowerCase(Locale.ROOT).contains(q))
                .collect(Collectors.toList());
    }

    public void awardPointsForSpend(String guestId, double amountSpent) {
        Guest guest = getGuest(guestId);
        int pointsEarned = (int) Math.floor(amountSpent / 1.0); // 1 point per $1 spent
        guest.addLoyaltyPoints(pointsEarned);
    }
}
