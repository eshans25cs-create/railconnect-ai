package com.railconnectai;

import com.railconnectai.authentication.RegistrationRequest;
import com.railconnectai.authentication.RegistrationService;
import com.railconnectai.trains.TrainService;
import com.railconnectai.users.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"demo", "test"})
class RailConnectApplicationTests {

    @Autowired
    private RegistrationService registrationService;

    @Autowired
    private TrainService trainService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextLoadsAndSeededTrainsExist() {
        assertThat(trainService.getAllStations()).isNotEmpty();
        assertThat(trainService.getAllActiveTrains()).isNotEmpty();
    }

    @Test
    void healthEndpointReturnsDemoMode() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.mode").value("DEMO"));
    }

    @Test
    void registerPassengerPersistsUserAndPreventsDuplicates() {
        RegistrationRequest req = new RegistrationRequest();
        req.setFullName("Priya Nair");
        req.setEmail("priya.nair@example.com");
        req.setMobileNumber("9811122233");
        req.setPassword("StrongPass@2026");
        req.setConfirmPassword("StrongPass@2026");
        req.setTermsAccepted(true);

        User saved = registrationService.registerPassenger(req).user();
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getEmail()).isEqualTo("priya.nair@example.com");

        assertThatThrownBy(() -> registrationService.registerPassenger(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already exists");
    }
}
