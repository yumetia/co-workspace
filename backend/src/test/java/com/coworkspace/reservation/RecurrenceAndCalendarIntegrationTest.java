package com.coworkspace.reservation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.coworkspace.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** Réservations récurrentes (tout ou rien), calendrier (titres privés masqués) et historique. */
class RecurrenceAndCalendarIntegrationTest extends IntegrationTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    /** Prochain lundi (au moins demain) : la 1re occurrence est toujours dans les 30 jours, la 8e au-delà. */
    private static final LocalDate DAY = LocalDate.now(PARIS).plusDays(1)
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

    private ResultActions book(String token, LocalDate date, String start, String end, String extra)
            throws Exception {
        String json = """
                {"spaceId":%d,"date":"%s","startTime":"%s","endTime":"%s","title":"Réunion"%s}
                """.formatted(atlas, date, start, end, extra);
        return mockMvc.perform(post("/api/reservations").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions bookWeekly(String token, String start, String end, int weeks) throws Exception {
        return book(token, DAY, start, end, ",\"recurrence\":{\"weeks\":%d}".formatted(weeks));
    }

    private long seriesId(ResultActions created) throws Exception {
        String json = created.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$[0].seriesId")).longValue();
    }

    private int countConfirmed(long seriesId) {
        return jdbc.queryForObject(
                "SELECT count(*) FROM reservations WHERE series_id = ? AND status = 'CONFIRMED'", Integer.class, seriesId);
    }

    @Test
    void seriesCanLastEightWeeksEvenBeyondThirtyDays() throws Exception {
        String lastStart = DAY.plusWeeks(7).atTime(9, 0).atZone(PARIS).toInstant().toString();

        bookWeekly(alice, "09:00", "10:00", 8)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$", hasSize(8)))
                .andExpect(jsonPath("$[7].startAt").value(lastStart));
    }

    @Test
    void oneTakenDateRefusesTheWholeSeriesAndListsIt() throws Exception {
        LocalDate taken = DAY.plusWeeks(3);
        book(bob, taken, "10:00", "11:00", "").andExpect(status().isCreated());

        bookWeekly(alice, "09:00", "10:30", 8)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.conflictingDates", contains(taken.toString())));

        Integer created = jdbc.queryForObject("""
                SELECT count(*) FROM reservations r JOIN users u ON u.id = r.user_id
                WHERE u.email = 'alice@example.com'
                """, Integer.class);
        assertThat(created).as("tout ou rien : aucune occurrence créée").isZero();
    }

    @Test
    void cancellingASeriesLeavesOtherSeriesUntouched() throws Exception {
        long morning = seriesId(bookWeekly(alice, "09:00", "10:00", 4));
        long afternoon = seriesId(bookWeekly(alice, "14:00", "15:00", 4));

        mockMvc.perform(delete("/api/reservations/series/{id}", morning).header("Authorization", bearer(bob)))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/reservations/series/{id}", morning).header("Authorization", bearer(alice)))
                .andExpect(status().isNoContent());

        assertThat(countConfirmed(morning)).isZero();
        assertThat(countConfirmed(afternoon)).isEqualTo(4);
    }

    @Test
    void privateTitleIsHiddenFromOtherMembersButNotFromAdmin() throws Exception {
        book(alice, DAY, "09:00", "10:00", ",\"title\":\"Entretien confidentiel\"").andExpect(status().isCreated());
        book(alice, DAY, "11:00", "12:00", ",\"title\":\"Atelier ouvert\",\"visibility\":\"PUBLIC\"")
                .andExpect(status().isCreated());

        calendar(bob)
                .andExpect(jsonPath("$[*].title", contains("Occupé", "Atelier ouvert")))
                .andExpect(jsonPath("$[0].ownerName").doesNotExist())
                .andExpect(jsonPath("$[*].mine", everyItem(is(false))));
        calendar(admin)
                .andExpect(jsonPath("$[*].title", contains("Entretien confidentiel", "Atelier ouvert")));
        calendar(alice)
                .andExpect(jsonPath("$[0].title").value("Entretien confidentiel"))
                .andExpect(jsonPath("$[0].mine").value(true));
    }

    private ResultActions calendar(String token) throws Exception {
        return mockMvc.perform(get("/api/reservations").header("Authorization", bearer(token))
                        .param("from", DAY.toString()).param("to", DAY.plusDays(1).toString())
                        .param("spaceId", String.valueOf(atlas)))
                .andExpect(status().isOk());
    }

    @Test
    void historyContainsFinishedAndCancelledReservations() throws Exception {
        long userId = userRepository.findByEmail("alice@example.com").orElseThrow().getId();
        Instant lastWeek = Instant.now().minus(7, ChronoUnit.DAYS);
        jdbc.update("INSERT INTO reservations (user_id, space_id, title, start_at, end_at) VALUES (?, ?, 'Passée', ?, ?)",
                userId, atlas, java.sql.Timestamp.from(lastWeek), java.sql.Timestamp.from(lastWeek.plusSeconds(3600)));
        book(alice, DAY, "09:00", "10:00", ",\"title\":\"À venir\"").andExpect(status().isCreated());
        String json = book(alice, DAY, "14:00", "15:00", ",\"title\":\"Annulée\"")
                .andReturn().getResponse().getContentAsString();
        long cancelled = ((Number) JsonPath.read(json, "$[0].id")).longValue();
        mockMvc.perform(delete("/api/reservations/{id}", cancelled).header("Authorization", bearer(alice)))
                .andExpect(status().isNoContent());

        mine("upcoming").andExpect(jsonPath("$[*].title", contains("À venir")));
        mine("past").andExpect(jsonPath("$[*].title", contains("Annulée", "Passée")));
    }

    private ResultActions mine(String scope) throws Exception {
        return mockMvc.perform(get("/api/reservations/me").header("Authorization", bearer(alice))
                        .param("scope", scope))
                .andExpect(status().isOk());
    }

    @Test
    void seriesLongerThanEightWeeksIsRejected() throws Exception {
        bookWeekly(alice, "09:00", "10:00", 9).andExpect(status().isBadRequest());
    }
}
