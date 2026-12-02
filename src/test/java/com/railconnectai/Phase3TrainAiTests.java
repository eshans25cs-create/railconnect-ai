package com.railconnectai;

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
class Phase3TrainAiTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void trainSearchAndRouteEndpointsReturnSeededDemoTrains() throws Exception {
        mockMvc.perform(get("/api/v1/trains/search")
                        .param("source", "NDLS")
                        .param("destination", "HYB"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))))
                .andExpect(jsonPath("$[*].trainNumber", hasItems("12708", "12722", "12724")));

        mockMvc.perform(get("/api/v1/trains/1/route"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))));
    }

    @Test
    void aiRecommendationEnforcesHardArrivalDeadline() throws Exception {
        String requestJson = """
                {
                  "sourceCode": "NDLS",
                  "destinationCode": "HYB",
                  "journeyDate": "2026-12-15",
                  "passengers": 1,
                  "preferredClass": "3A",
                  "hardArrivalDeadline": "08:00:00",
                  "preferencePriority": "BALANCED"
                }
                """;

        mockMvc.perform(post("/api/v1/ai/recommend-trains")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dataSourceLabel").value("DEMO DATA"))
                .andExpect(jsonPath("$.fastest.trainNumber").value("12708"))
                .andExpect(jsonPath("$.cheapest.trainNumber").value("12722"))
                .andExpect(jsonPath("$.earliestArrival.trainNumber").value("12722"))
                .andExpect(jsonPath("$.allEligible[*].trainNumber", not(hasItem("12724"))))
                .andExpect(jsonPath("$.alternativesAfterDeadline[*].trainNumber", hasItem("12724")));
    }

    @Test
    void aiAssistantAnswersTrainAndSafetyQueriesUsingBackendData() throws Exception {
        mockMvc.perform(post("/api/v1/ai/assistant")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"Which train reaches Hyderabad before 8 AM?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.intent").value("TRAIN_RECOMMENDATION"))
                .andExpect(jsonPath("$.answer", containsString("DEMO DATA")))
                .andExpect(jsonPath("$.answer", containsString("12708")));

        mockMvc.perform(post("/api/v1/ai/assistant")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"What should I do in an emergency or theft?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.intent").value("SAFETY_EMERGENCY"))
                .andExpect(jsonPath("$.answer", containsString("139")));
    }
}
