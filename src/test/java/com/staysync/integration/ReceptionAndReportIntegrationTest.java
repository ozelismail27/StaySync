package com.staysync.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.staysync.domain.enums.ReservationStatus;
import com.staysync.domain.enums.RoomStatus;
import com.staysync.repository.ReservationRepository;
import com.staysync.repository.RoomRepository;
import com.staysync.service.ReportService;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Tag("integration")
@Transactional
@WithMockUser(username = "admin", roles = {"ADMIN"})
class ReceptionAndReportIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    private long createRoom(String roomNumber, String basePrice) throws Exception {
        String payload = """
                {
                  "roomNumber": "%s",
                  "roomType": "STANDARD",
                  "basePrice": %s,
                  "capacity": 2,
                  "floor": 1
                }
                """.formatted(roomNumber, basePrice);

        MvcResult result = mockMvc.perform(post("/api/v1/rooms")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }

    private long createConfirmedReservation(long roomId, String checkIn, String checkOut) throws Exception {
        String payload = """
                {
                  "roomId": %d,
                  "guestName": "Test Misafir",
                  "guestEmail": "misafir@example.com",
                  "guestPhone": "05551234567",
                  "guestCount": 2,
                  "checkInDate": "%s",
                  "checkOutDate": "%s",
                  "confirmImmediately": true
                }
                """.formatted(roomId, checkIn, checkOut);

        MvcResult result = mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void shouldCheckInAndSetRoomOccupiedInDb() throws Exception {
        long roomId = createRoom("401", "1000.00");
        long reservationId = createConfirmedReservation(roomId, "2027-05-01", "2027-05-03");

        mockMvc.perform(post("/api/v1/reception/reservations/{id}/check-in", reservationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CHECKED_IN"));

        assertEquals(RoomStatus.OCCUPIED, roomRepository.findById(roomId).orElseThrow().getStatus());
        assertEquals(ReservationStatus.CHECKED_IN, reservationRepository.findById(reservationId).orElseThrow().getStatus());
    }

    @Test
    void shouldCheckOutAndSetReservationCheckedOut() throws Exception {
        long roomId = createRoom("402", "1100.00");
        long reservationId = createConfirmedReservation(roomId, "2027-05-05", "2027-05-07");

        mockMvc.perform(post("/api/v1/reception/reservations/{id}/check-in", reservationId))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/reception/reservations/{id}/check-out", reservationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requiresCleaning\": true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CHECKED_OUT"));

        assertEquals(ReservationStatus.CHECKED_OUT, reservationRepository.findById(reservationId).orElseThrow().getStatus());
        assertEquals(RoomStatus.OUT_OF_CHECKOUT, roomRepository.findById(roomId).orElseThrow().getStatus());
    }

    @Test
    void shouldCompleteHousekeepingAfterCheckOutAndMakeRoomAvailable() throws Exception {
        long roomId = createRoom("403", "1200.00");
        long reservationId = createConfirmedReservation(roomId, "2027-05-10", "2027-05-12");

        mockMvc.perform(post("/api/v1/reception/reservations/{id}/check-in", reservationId))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/reception/reservations/{id}/check-out", reservationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requiresCleaning\": true}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/reception/rooms/{roomId}/housekeeping-complete", roomId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AVAILABLE"));

        assertEquals(RoomStatus.AVAILABLE, roomRepository.findById(roomId).orElseThrow().getStatus());
    }

    @Test
    void shouldRejectCheckInForAlreadyCheckedOutReservation() throws Exception {
        long roomId = createRoom("404", "1300.00");
        long reservationId = createConfirmedReservation(roomId, "2027-05-15", "2027-05-17");

        mockMvc.perform(post("/api/v1/reception/reservations/{id}/check-in", reservationId))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/reception/reservations/{id}/check-out", reservationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requiresCleaning\": false}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/reception/reservations/{id}/check-in", reservationId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        assertEquals(ReservationStatus.CHECKED_OUT, reservationRepository.findById(reservationId).orElseThrow().getStatus());
    }

    @Test
    void shouldReturnAccurateRevenueAndOccupancyReportFromDb() throws Exception {
        long roomId = createRoom("405", "1000.00");
        createConfirmedReservation(roomId, "2027-11-01", "2027-11-03");

        MvcResult result = mockMvc.perform(get("/reports")
                        .param("startDate", "2027-11-01")
                        .param("endDate", "2027-11-02"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("report"))
                .andReturn();

        var report = (ReportService.RevenueOccupancyReport) result.getModelAndView().getModel().get("report");
        assertNotNull(report);
        assertEquals(1L, report.totalRooms());
        assertEquals(1L, report.reservationCount());
        assertEquals(2L, report.roomNightsSold());
        assertEquals(0, new BigDecimal("2000.00").compareTo(report.totalRevenue()));
        assertEquals(100.0, report.occupancyRate(), 0.01);
    }
}
