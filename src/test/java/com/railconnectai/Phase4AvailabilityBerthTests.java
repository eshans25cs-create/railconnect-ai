package com.railconnectai;

import com.railconnectai.coaches.CoachRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"demo", "test"})
class Phase4AvailabilityBerthTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CoachRepository coachRepository;

    @Test
    void availabilityEndpointReturnsDemoCoachesAndRejectsUnsupportedClass() throws Exception {
        mockMvc.perform(get("/api/v1/trains/1/availability")
                        .param("travelClass", "3A")
                        .param("date", "2026-12-15"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.demoData").value(true))
                .andExpect(jsonPath("$.totalAvailableBerths", greaterThan(0)))
                .andExpect(jsonPath("$.coachNumbers", hasItems("B1", "B2")))
                .andExpect(jsonPath("$.coaches", hasSize(2)));

        // Train 1 is Mumbai Tejas Rajdhani (3A, 2A, 1A only) -> SL is unsupported
        mockMvc.perform(get("/api/v1/trains/1/availability")
                        .param("travelClass", "SL"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("does not support class SL")));
    }

    @Test
    void berthRecommendationReturnsThreeTiersAndDisclaimer() throws Exception {
        String body = """
                {
                  "trainId": 1,
                  "travelClass": "3A",
                  "journeyDate": "2026-12-15",
                  "passengers": 1,
                  "preferredBerth": "LOWER",
                  "windowPreferred": true,
                  "groupTogether": false,
                  "accessibilityRequired": true
                }
                """;

        mockMvc.perform(post("/api/v1/ai/recommend-berths")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disclaimer", containsString("not a guarantee")))
                .andExpect(jsonPath("$.bestMatch").isNotEmpty())
                .andExpect(jsonPath("$.bestMatch.berthType").value("LOWER"))
                .andExpect(jsonPath("$.alternativeBerth").isNotEmpty())
                .andExpect(jsonPath("$.otherAvailableOptions", not(empty())));
    }

    @Test
    void coachSeatsEndpointReturnsBerthsForCoach() throws Exception {
        Long firstCoachId = coachRepository.findAll().get(0).getId();
        mockMvc.perform(get("/api/v1/coaches/" + firstCoachId + "/seats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", not(empty())))
                .andExpect(jsonPath("$[0].berthNumber").value(1));
    }
}
