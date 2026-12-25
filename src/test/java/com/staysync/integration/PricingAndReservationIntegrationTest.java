package com.staysync.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.staysync.domain.entity.Reservation;
import com.staysync.domain.enums.ReservationStatus;
import com.staysync.repository.ReservationRepository;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Tag("integration")
@Transactional
@WithMockUser(username = "admin", roles = {"ADMIN"})
class PricingAndReservationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ReservationRepository reservationRepository;

    private long createRoom(String roomNumber, String roomType, String basePrice) throws Exception {
        String payload = """
                {
                  "roomNumber": "%s",
                  "roomType": "%s",
                  "basePrice": %s,
                  "capacity": 2,
                  "floor": 1
                }
                """.formatted(roomNumber, roomType, basePrice);

        MvcResult result = mockMvc.perform(post("/api/v1/rooms")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }

    private String reservationPayload(
            long roomId,
            String guestName,
            String guestEmail,
            String checkIn,
            String checkOut,
            boolean confirmImmediately
    ) {
        return """
                {
                  "roomId": %d,
                  "guestName": "%s",
                  "guestEmail": "%s",
                  "guestPhone": "05551234567",
                  "guestCount": 2,
                  "checkInDate": "%s",
                  "checkOutDate": "%s",
                  "confirmImmediately": %s
                }
                """.formatted(roomId, guestName, guestEmail, checkIn, checkOut, confirmImmediately);
    }

    @Test
    void shouldCreateAndListPricingRules() throws Exception {
        String rulePayload = """
                {
                  "name": "Yaz Sezonu Artışı",
                  "ruleType": "SEASONAL",
                  "adjustmentType": "PERCENTAGE",
                  "adjustmentValue": 25.00,
                  "roomType": "STANDARD",
                  "startDate": "2027-06-01",
                  "endDate": "2027-08-31",
                  "priority": 10,
                  "active": true,
                  "description": "Yaz ayları için %25 artış"
                }
                """;

        mockMvc.perform(post("/api/v1/pricing-rules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rulePayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Yaz Sezonu Artışı"))
                .andExpect(jsonPath("$.ruleType").value("SEASONAL"))
                .andExpect(jsonPath("$.adjustmentType").value("PERCENTAGE"))
                .andExpect(jsonPath("$.adjustmentValue").value(25.00))
                .andExpect(jsonPath("$.active").value(true));

        mockMvc.perform(get("/api/v1/pricing-rules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Yaz Sezonu Artışı"));
    }

    @Test
    void shouldPersistCalculatedTotalPriceAfterPricingRule() throws Exception {
        long roomId = createRoom("301", "STANDARD", "1000.00");

        String rulePayload = """
                {
                  "name": "Temmuz Zammı",
                  "ruleType": "SEASONAL",
                  "adjustmentType": "PERCENTAGE",
                  "adjustmentValue": 20.00,
                  "roomType": "STANDARD",
                  "startDate": "2027-07-01",
                  "endDate": "2027-07-10",
                  "priority": 1,
                  "active": true
                }
                """;

        mockMvc.perform(post("/api/v1/pricing-rules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rulePayload))
                .andExpect(status().isCreated());

        MvcResult result = mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservationPayload(roomId, "Ali Veli", "ali@example.com", "2027-07-02", "2027-07-04", false)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nights").value(2))
                .andExpect(jsonPath("$.totalAmount").value(2400.00))
                .andReturn();

        long reservationId = objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
        Reservation saved = reservationRepository.findById(reservationId).orElseThrow();
        assertEquals(0, new BigDecimal("2400.00").compareTo(saved.getTotalAmount()));
    }

    @Test
    void shouldRejectOverlappingReservationAndNotPersistToDb() throws Exception {
        long roomId = createRoom("302", "DELUXE", "1500.00");

        mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservationPayload(roomId, "İlk Misafir", "ilk@example.com", "2027-08-10", "2027-08-15", true)))
                .andExpect(status().isCreated());

        assertEquals(1L, reservationRepository.count());

        mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservationPayload(roomId, "İkinci Misafir", "ikinci@example.com", "2027-08-12", "2027-08-16", false)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        assertEquals(1L, reservationRepository.count());
    }

    @Test
    void shouldAllowReservationWhenCheckInEqualsExistingCheckOut() throws Exception {
        long roomId = createRoom("303", "STANDARD", "1200.00");

        mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservationPayload(roomId, "Misafir Bir", "bir@example.com", "2027-09-01", "2027-09-05", true)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservationPayload(roomId, "Misafir İki", "iki@example.com", "2027-09-05", "2027-09-08", true)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.checkInDate").value("2027-09-05"))
                .andExpect(jsonPath("$.checkOutDate").value("2027-09-08"));

        assertEquals(2L, reservationRepository.count());
    }

    @Test
    void shouldAllowNewReservationOnSameDatesAfterCancellation() throws Exception {
        long roomId = createRoom("304", "SUITE", "2500.00");

        MvcResult firstResult = mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservationPayload(roomId, "İptal Eden", "iptal@example.com", "2027-10-10", "2027-10-14", true)))
                .andExpect(status().isCreated())
                .andReturn();

        long firstReservationId = objectMapper.readTree(firstResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/reservations/{id}/cancel", firstReservationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservationPayload(roomId, "Yeni Misafir", "yeni@example.com", "2027-10-10", "2027-10-14", true)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        assertEquals(ReservationStatus.CANCELLED, reservationRepository.findById(firstReservationId).orElseThrow().getStatus());
        assertEquals(2L, reservationRepository.count());
    }
}
