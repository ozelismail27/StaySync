package com.staysync.integration;

import com.staysync.domain.entity.Amenity;
import com.staysync.domain.entity.Invoice;
import com.staysync.domain.entity.MaintenanceTicket;
import com.staysync.domain.entity.Room;
import com.staysync.domain.entity.RoomAmenity;
import com.staysync.domain.enums.RoomStatus;
import com.staysync.domain.enums.RoomType;
import com.staysync.dto.ReservationDtos;
import com.staysync.repository.AmenityRepository;
import com.staysync.repository.InvoiceRepository;
import com.staysync.repository.MaintenanceTicketRepository;
import com.staysync.repository.PaymentRepository;
import com.staysync.repository.RoomAmenityRepository;
import com.staysync.repository.RoomRepository;
import com.staysync.service.ReservationService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Tag("integration")
@Transactional
class SecurityAndOperationsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private AmenityRepository amenityRepository;

    @Autowired
    private RoomAmenityRepository roomAmenityRepository;

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private MaintenanceTicketRepository maintenanceTicketRepository;

    @Test
    void shouldDenyAccessForHousekeepingToAdminPages() throws Exception {
        mockMvc.perform(get("/users").with(user("housekeeping").roles("HOUSEKEEPING")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/audit-logs").with(user("housekeeping").roles("HOUSEKEEPING")))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowAdminAccessToUsersAndAuditLogs() throws Exception {
        mockMvc.perform(get("/users").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/audit-logs").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void shouldCreateAmenityAndAssignToRoomInDb() throws Exception {
        mockMvc.perform(post("/amenities")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("name", "Jakuzi")
                        .param("description", "Özel spa jakuzi"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/amenities"));

        Amenity amenity = amenityRepository.findByNameIgnoreCase("Jakuzi").orElseThrow();
        Room room = roomRepository.save(
                new Room("601", RoomType.SUITE, new BigDecimal("3500.00"), 2, RoomStatus.AVAILABLE, 6, "Suit")
        );
        roomAmenityRepository.save(new RoomAmenity(room, amenity));

        List<RoomAmenity> assigned = roomAmenityRepository.findByRoomId(room.getId());
        assertFalse(assigned.isEmpty());
        assertEquals("Jakuzi", assigned.get(0).getAmenity().getName());
    }

    @Test
    void shouldCreateInvoiceAndPaymentWithConsistentAmounts() throws Exception {
        Room room = roomRepository.save(
                new Room("602", RoomType.STANDARD, new BigDecimal("1000.00"), 2, RoomStatus.AVAILABLE, 6, "Standart")
        );
        var reservation = reservationService.createReservation(new ReservationDtos.ReservationRequest(
                room.getId(),
                "Kerem Kaya",
                "kerem@example.com",
                "05551112233",
                2,
                LocalDate.now().plusDays(4),
                LocalDate.now().plusDays(6),
                true,
                null
        ));

        mockMvc.perform(post("/invoices")
                        .with(user("reception").roles("RECEPTIONIST"))
                        .with(csrf())
                        .param("reservationId", String.valueOf(reservation.getId())))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/invoices"));

        Invoice invoice = invoiceRepository.findByReservationId(reservation.getId()).get(0);
        assertEquals(0, invoice.getTotalAmount().compareTo(invoice.getSubtotal().add(invoice.getTaxAmount())));
        assertEquals("ISSUED", invoice.getStatus());

        mockMvc.perform(post("/payments")
                        .with(user("reception").roles("RECEPTIONIST"))
                        .with(csrf())
                        .param("invoiceId", String.valueOf(invoice.getId()))
                        .param("amount", invoice.getTotalAmount().toString())
                        .param("paymentMethod", "CREDIT_CARD")
                        .param("referenceCode", "POS-9988"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/payments"));

        Invoice paidInvoice = invoiceRepository.findById(invoice.getId()).orElseThrow();
        assertEquals("PAID", paidInvoice.getStatus());
        assertEquals(1, paymentRepository.findByInvoiceId(invoice.getId()).size());
    }

    @Test
    void shouldCreateAndResolveMaintenanceTicket() throws Exception {
        Room room = roomRepository.save(
                new Room("603", RoomType.DELUXE, new BigDecimal("2000.00"), 2, RoomStatus.AVAILABLE, 6, "Deluxe")
        );

        mockMvc.perform(post("/maintenance")
                        .with(user("housekeeping").roles("HOUSEKEEPING"))
                        .with(csrf())
                        .param("roomId", String.valueOf(room.getId()))
                        .param("title", "Klima Arızası")
                        .param("description", "Soğutma yapmıyor")
                        .param("priority", "HIGH"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/maintenance"));

        MaintenanceTicket openTicket = maintenanceTicketRepository.findByStatusOrderByCreatedAtDesc("OPEN").get(0);
        assertEquals("Klima Arızası", openTicket.getTitle());
        assertEquals("HIGH", openTicket.getPriority());

        mockMvc.perform(post("/maintenance/{id}/resolve", openTicket.getId())
                        .with(user("housekeeping").roles("HOUSEKEEPING"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/maintenance"));

        MaintenanceTicket resolved = maintenanceTicketRepository.findById(openTicket.getId()).orElseThrow();
        assertEquals("RESOLVED", resolved.getStatus());
    }
}
