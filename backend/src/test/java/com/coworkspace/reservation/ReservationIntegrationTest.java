package com.coworkspace.reservation;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.coworkspace.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** Réserver, modifier, annuler : conflits et droits, sur une vraie base PostgreSQL. */
class ReservationIntegrationTest extends IntegrationTest {

    /** Prochain lundi (au moins demain) : toujours dans le futur et dans la limite des 30 jours. */
    private static final LocalDate DAY = LocalDate.now(ZoneId.of("Europe/Paris")).plusDays(1)
            .with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));

    private String alice;
    private String bob;
    private String admin;
    private long atlas;

    @BeforeEach
    void setUp() throws Exception {
        createActiveUser("alice@example.com");
        createActiveUser("bob@example.com");
        createAdmin("admin@example.com");
        alice = tokenFor("alice@example.com");
        bob = tokenFor("bob@example.com");
        admin = tokenFor("admin@example.com");
        atlas = jdbc.queryForObject("SELECT id FROM spaces WHERE name = 'Salle Atlas'", Long.class);
        jdbc.update("UPDATE spaces SET active = TRUE");
    }

    private static String body(long spaceId, String start, String end) {
        return """
                {"spaceId":%d,"date":"%s","startTime":"%s","endTime":"%s","title":"Réunion"}
                """.formatted(spaceId, DAY, start, end);
    }

    private ResultActions book(String token, String start, String end) throws Exception {
        return mockMvc.perform(post("/api/reservations").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(body(atlas, start, end)));
    }

    private long bookId(String token, String start, String end) throws Exception {
        String json = book(token, start, end).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$[0].id")).longValue();
    }

    private ResultActions move(String token, long id, String start, String end) throws Exception {
        return mockMvc.perform(put("/api/reservations/{id}", id).header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(body(atlas, start, end)));
    }

    private ResultActions cancel(String token, long id) throws Exception {
        return mockMvc.perform(delete("/api/reservations/{id}", id).header("Authorization", bearer(token)));
    }

    @Test
    void overlappingSlotIsRefusedWithClearMessageButAdjacentSlotIsAccepted() throws Exception {
        book(alice, "09:00", "11:00")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].visibility").value("PRIVATE"))
                .andExpect(jsonPath("$[0].status").value("CONFIRMED"));

        book(bob, "10:00", "12:00")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Ce créneau est déjà réservé pour Salle Atlas."));
        book(bob, "11:00", "12:00").andExpect(status().isCreated());
    }

    @Test
    void movingAReservationDoesNotConflictWithItself() throws Exception {
        long id = bookId(alice, "09:00", "11:00");

        move(alice, id, "09:30", "10:45")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startAt").value(DAY.atTime(9, 30).atZone(ZoneId.of("Europe/Paris"))
                        .toInstant().toString()));
    }


    @Test
    void onlyOwnerOrAdminCanManageAReservation() throws Exception {
        long id = bookId(alice, "09:00", "11:00");

        move(bob, id, "13:00", "14:00").andExpect(status().isForbidden());
        cancel(bob, id).andExpect(status().isForbidden());

        cancel(admin, id).andExpect(status().isNoContent());
        cancel(alice, id).andExpect(status().isConflict());
    }

    @Test
    void cancelledSlotCanBeBookedAgain() throws Exception {
        long id = bookId(alice, "09:00", "11:00");
        cancel(alice, id).andExpect(status().isNoContent());

        book(bob, "09:00", "11:00").andExpect(status().isCreated());
    }

    @Test
    void inactiveSpaceCannotBeBooked() throws Exception {
        jdbc.update("UPDATE spaces SET active = FALSE WHERE id = ?", atlas);

        book(alice, "09:00", "10:00")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(ReservationService.SPACE_UNAVAILABLE));
    }

}
