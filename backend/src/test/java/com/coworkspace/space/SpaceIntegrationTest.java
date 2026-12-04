package com.coworkspace.space;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.coworkspace.support.IntegrationTest;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Consultation des espaces : filtres et statut actuel calculé à partir des réservations. */
class SpaceIntegrationTest extends IntegrationTest {

    private static final String EMAIL = "alice@example.com";

    private String token;

    @BeforeEach
    void logIn() throws Exception {
        createActiveUser(EMAIL);
        token = tokenFor(EMAIL);
    }

    @Test
    void filtersAreCombined() throws Exception {
        Long visio = jdbc.queryForObject("SELECT id FROM equipments WHERE name = 'Visioconférence'", Long.class);

        mockMvc.perform(get("/api/spaces").header("Authorization", bearer(token))
                        .param("type", "MEETING_ROOM")
                        .param("equipment", visio.toString())
                        .param("minCapacity", "8"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", containsInAnyOrder("Salle Odyssée", "Salle Zénith")));
    }

    @Test
    void spaceMustHaveEveryRequestedEquipment() throws Exception {
        Long projector = jdbc.queryForObject("SELECT id FROM equipments WHERE name = 'Vidéoprojecteur'", Long.class);
        Long tv = jdbc.queryForObject("SELECT id FROM equipments WHERE name = 'Écran TV'", Long.class);

        mockMvc.perform(get("/api/spaces").header("Authorization", bearer(token))
                        .param("equipment", projector.toString())
                        .param("equipment", tv.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Salle Zénith"));
    }

    @Test
    void ongoingReservationMakesTheSpaceOccupied() throws Exception {
        long spaceId = jdbc.queryForObject("SELECT id FROM spaces WHERE name = 'Salle Atlas'", Long.class);
        long userId = userRepository.findByEmail(EMAIL).orElseThrow().getId();
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        jdbc.update("INSERT INTO reservations (user_id, space_id, title, start_at, end_at) VALUES (?, ?, 'Point', ?, ?)",
                userId, spaceId, Timestamp.from(now.minusSeconds(1800)), Timestamp.from(now.plusSeconds(1800)));

        mockMvc.perform(get("/api/spaces/status").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.spaceId == %d)].status".formatted(spaceId)).value("OCCUPIED"));
    }

}
