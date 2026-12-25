package com.staysync.service;

import com.staysync.domain.entity.Guest;
import com.staysync.domain.entity.Room;
import com.staysync.domain.enums.RoomStatus;
import com.staysync.domain.enums.RoomType;
import com.staysync.dto.GuestDtos;
import com.staysync.dto.RoomDtos;
import com.staysync.exception.BusinessRuleException;
import com.staysync.repository.GuestRepository;
import com.staysync.repository.RoomRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoomAndGuestValidationTest {

    private static Validator validator;

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private GuestRepository guestRepository;

    private RoomService roomService;
    private GuestService guestService;

    @BeforeAll
    static void initValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @BeforeEach
    void setUp() {
        roomService = new RoomService(roomRepository);
        guestService = new GuestService(guestRepository);
    }

    @Test
    void createRoomRejectsDuplicateRoomNumber() {
        when(roomRepository.existsByRoomNumber("101")).thenReturn(true);

        var request = new RoomDtos.RoomRequest("101", RoomType.STANDARD, new BigDecimal("1500.00"), 2, null, 1, null);
        assertThrows(BusinessRuleException.class, () -> roomService.createRoom(request));
    }

    @Test
    void updateRoomStatusRejectsManualChangeFromOccupied() {
        Room occupiedRoom = new Room("101", RoomType.STANDARD, new BigDecimal("1500.00"), 2, RoomStatus.OCCUPIED, 1, null);
        occupiedRoom.setId(1L);
        when(roomRepository.findById(1L)).thenReturn(Optional.of(occupiedRoom));

        assertThrows(BusinessRuleException.class, () -> roomService.updateStatus(1L, RoomStatus.AVAILABLE));
    }

    @Test
    void roomRequestValidationCatchesBlankNumberNegativePriceAndZeroCapacity() {
        var invalidRoom = new RoomDtos.RoomRequest(" ", RoomType.STANDARD, new BigDecimal("-50.00"), 0, null, 1, null);
        Set<ConstraintViolation<RoomDtos.RoomRequest>> violations = validator.validate(invalidRoom);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("roomNumber")));
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("basePrice")));
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("capacity")));
    }

    @Test
    void createGuestRejectsDuplicateEmail() {
        when(guestRepository.existsByEmailIgnoreCase("ayse@example.com")).thenReturn(true);

        var request = new GuestDtos.GuestRequest("Ayse", "ayse@example.com", null, null, null);
        assertThrows(BusinessRuleException.class, () -> guestService.createGuest(request));
    }

    @Test
    void updateGuestRejectsEmailOwnedByAnotherGuest() {
        Guest existing = new Guest("Ayse", "ayse@example.com", null, null, null);
        existing.setId(1L);
        Guest other = new Guest("Mehmet", "mehmet@example.com", null, null, null);
        other.setId(2L);

        when(guestRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(guestRepository.findByEmailIgnoreCase("mehmet@example.com")).thenReturn(Optional.of(other));

        var request = new GuestDtos.GuestRequest("Ayse", "mehmet@example.com", null, null, null);
        assertThrows(BusinessRuleException.class, () -> guestService.updateGuest(1L, request));
    }

    @Test
    void guestRequestValidationCatchesBlankNameAndInvalidEmail() {
        var invalidGuest = new GuestDtos.GuestRequest("", "not-an-email", null, null, null);
        Set<ConstraintViolation<GuestDtos.GuestRequest>> violations = validator.validate(invalidGuest);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("fullName")));
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("email")));
    }

    @Test
    void createGuestNormalizesEmailToLowercase() {
        when(guestRepository.existsByEmailIgnoreCase("ali@example.com")).thenReturn(false);
        when(guestRepository.save(any(Guest.class))).thenAnswer(inv -> inv.getArgument(0));

        var request = new GuestDtos.GuestRequest("  Ali Veli  ", "  ALI@EXAMPLE.COM ", "555", null, null);
        Guest saved = guestService.createGuest(request);

        assertEquals("Ali Veli", saved.getFullName());
        assertEquals("ali@example.com", saved.getEmail());
    }
}
