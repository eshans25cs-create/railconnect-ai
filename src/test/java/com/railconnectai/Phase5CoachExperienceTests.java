package com.railconnectai;

import com.railconnectai.coaches.CoachRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"demo", "test"})
class Phase5CoachExperienceTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CoachRepository coachRepository;

    @Test
    void coachLayoutAndMediaEndpointsReturnSimulationMetadata() throws Exception {
        Long coachId = coachRepository.findAll().get(0).getId();

        mockMvc.perform(get("/api/v1/coaches/" + coachId + "/layout"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.simulationOnly").value(true))
                .andExpect(jsonPath("$.totalBays", greaterThan(0)))
                .andExpect(jsonPath("$.totalBerths", greaterThan(0)));

        mockMvc.perform(get("/api/v1/coaches/" + coachId + "/media"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walkthroughStops", not(empty())))
                .andExpect(jsonPath("$.simulationNotice", containsString("not live browser WebGL")));
    }
}
