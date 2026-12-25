package com.staysync.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.staysync.domain.entity.Guest;
import com.staysync.repository.GuestRepository;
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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Tag("integration")
@Transactional
@WithMockUser(username = "admin", roles = {"ADMIN"})
class RoomAndGuestIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private GuestRepository guestRepository;

    @Test
    void shouldCreateAndListRooms() throws Exception {
        String payload = """
                {
                  "roomNumber": "101",
                  "roomType": "STANDARD",
                  "basePrice": 1500.00,
                  "capacity": 2,
                  "floor": 1,
                  "description": "Standart bahçe manzaralı oda"
                }
                """;

        mockMvc.perform(post("/api/v1/rooms")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.roomNumber").value("101"))
                .andExpect(jsonPath("$.roomType").value("STANDARD"))
                .andExpect(jsonPath("$.status").value("AVAILABLE"));

        mockMvc.perform(get("/api/v1/rooms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].roomNumber").value("101"));
    }

    @Test
    void shouldGetRoomByIdAndReturn404WhenNotFound() throws Exception {
        String payload = """
                {
                  "roomNumber": "202",
                  "roomType": "DELUXE",
                  "basePrice": 2400.00,
                  "capacity": 3,
                  "floor": 2,
                  "description": "Deniz manzaralı deluxe oda"
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/v1/rooms")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode created = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long roomId = created.get("id").asLong();

        mockMvc.perform(get("/api/v1/rooms/{id}", roomId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(roomId))
                .andExpect(jsonPath("$.roomNumber").value("202"))
                .andExpect(jsonPath("$.roomType").value("DELUXE"));

        mockMvc.perform(get("/api/v1/rooms/{id}", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void shouldReturn400WhenCreatingInvalidRoom() throws Exception {
        String invalidPayload = """
                {
                  "roomNumber": " ",
                  "roomType": null,
                  "basePrice": -100.00,
                  "capacity": 0
                }
                """;

        mockMvc.perform(post("/api/v1/rooms")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.validationErrors.roomNumber").exists())
                .andExpect(jsonPath("$.validationErrors.roomType").exists())
                .andExpect(jsonPath("$.validationErrors.basePrice").exists())
                .andExpect(jsonPath("$.validationErrors.capacity").exists());
    }

    @Test
    void shouldCreateAndUpdateGuest() throws Exception {
        mockMvc.perform(post("/guests")
                        .with(csrf())
                        .param("fullName", "Ayşe Yılmaz")
                        .param("email", "AYSE@EXAMPLE.COM")
                        .param("phone", "05551112233")
                        .param("identityNumber", "12345678901")
                        .param("notes", "VIP misafir"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/guests"))
                .andExpect(flash().attributeExists("successMessage"));

        Guest savedGuest = guestRepository.findByEmailIgnoreCase("ayse@example.com").orElse(null);
        assertNotNull(savedGuest);
        assertEquals("Ayşe Yılmaz", savedGuest.getFullName());
        assertEquals("ayse@example.com", savedGuest.getEmail());

        mockMvc.perform(post("/guests/{id}/update", savedGuest.getId())
                        .with(csrf())
                        .param("fullName", "Ayşe Kaya")
                        .param("email", "ayse.kaya@example.com")
                        .param("phone", "05559998877")
                        .param("identityNumber", "12345678901")
                        .param("notes", "Güncellenmiş not"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/guests"))
                .andExpect(flash().attributeExists("successMessage"));

        Guest updatedGuest = guestRepository.findById(savedGuest.getId()).orElseThrow();
        assertEquals("Ayşe Kaya", updatedGuest.getFullName());
        assertEquals("ayse.kaya@example.com", updatedGuest.getEmail());
        assertEquals("05559998877", updatedGuest.getPhone());
    }

    @Test
    void shouldSearchGuestsByQuery() throws Exception {
        mockMvc.perform(post("/guests")
                        .with(csrf())
                        .param("fullName", "Mehmet Demir")
                        .param("email", "mehmet.demir@example.com")
                        .param("phone", "05321002030")
                        .param("identityNumber", "11122233344"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/guests")
                        .with(csrf())
                        .param("fullName", "Zeynep Çelik")
                        .param("email", "zeynep.celik@example.com")
                        .param("phone", "05449008070")
                        .param("identityNumber", "55566677788"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/guests").param("query", "Demir"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mehmet Demir")))
                .andExpect(content().string(not(containsString("Zeynep Çelik"))));

        mockMvc.perform(get("/guests").param("query", "zeynep.celik@example.com"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Zeynep Çelik")))
                .andExpect(content().string(not(containsString("Mehmet Demir"))));
    }
}
