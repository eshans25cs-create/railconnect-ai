package com.railconnectai;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"demo", "test"})
class Phase8And9SafetyAdminTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void luggageReportUploadAndSupportUpdateWork() throws Exception {
        String luggageJson = """
                {
                  "passengerName": "Aarav Sharma",
                  "contactInfo": "passenger@railconnect.demo",
                  "trainNumber": "12952",
                  "journeyDate": "2026-12-10",
                  "coachNumber": "B1",
                  "berthNumber": "24",
                  "lastSeenStation": "Kota Junction",
                  "luggageCategory": "TROLLEY_BAG",
                  "luggageColor": "Navy Blue",
                  "description": "Navy blue hard-shell trolley with red tag"
                }
                """;

        var createRes = mockMvc.perform(post("/api/v1/reports/luggage")
                        .with(user("passenger@railconnect.demo").roles("PASSENGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(luggageJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andReturn();

        String body = createRes.getResponse().getContentAsString();
        String idStr = body.split("\"id\":")[1].split(",")[0].trim();

        MockMultipartFile validPhoto = new MockMultipartFile(
                "file", "bag.jpg", "image/jpeg", "fake-jpeg-bytes".getBytes());
        mockMvc.perform(multipart("/api/v1/reports/LUGGAGE/" + idStr + "/evidence")
                        .file(validPhoto)
                        .with(user("passenger@railconnect.demo").roles("PASSENGER")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.filename").value("bag.jpg"));

        MockMultipartFile badFile = new MockMultipartFile(
                "file", "malware.exe", "application/octet-stream", "bad".getBytes());
        mockMvc.perform(multipart("/api/v1/reports/LUGGAGE/" + idStr + "/evidence")
                        .file(badFile)
                        .with(user("passenger@railconnect.demo").roles("PASSENGER")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/v1/admin/luggage/" + idStr + "/status")
                        .with(user("luggage@railconnect.demo").roles("LUGGAGE_SUPPORT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"FOUND\",\"notes\":\"Located at Kota RPF lost property room\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FOUND"));
    }

    @Test
    void incidentPrivacyAndAdminRbacAreStrictlyEnforced() throws Exception {
        String incidentJson = """
                {
                  "passengerName": "Aarav Sharma",
                  "contactInfo": "passenger@railconnect.demo",
                  "category": "THEFT",
                  "incidentDate": "2026-12-10",
                  "trainNumber": "12952",
                  "coachNumber": "B1",
                  "incidentDescription": "Missing wallet reported near Vadodara"
                }
                """;

        var res = mockMvc.perform(post("/api/v1/reports/incidents")
                        .with(user("passenger@railconnect.demo").roles("PASSENGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(incidentJson))
                .andExpect(status().isCreated())
                .andReturn();

        String idStr = res.getResponse().getContentAsString().split("\"id\":")[1].split(",")[0].trim();

        // Passenger cannot access admin overview or incident queue
        mockMvc.perform(get("/api/v1/admin/overview")
                        .with(user("passenger@railconnect.demo").roles("PASSENGER")))
                .andExpect(status().isForbidden());

        // Booking support cannot access confidential incident evidence
        mockMvc.perform(get("/api/v1/admin/incidents")
                        .with(user("booking@railconnect.demo").roles("BOOKING_SUPPORT")))
                .andExpect(status().isForbidden());

        // Security officer cannot access booking/payment records
        mockMvc.perform(get("/api/v1/admin/bookings")
                        .with(user("security@railconnect.demo").roles("SECURITY_OFFICER")))
                .andExpect(status().isForbidden());

        // Security officer CAN access and update incident investigation
        mockMvc.perform(patch("/api/v1/admin/incidents/" + idStr + "/status")
                        .with(user("security@railconnect.demo").roles("SECURITY_OFFICER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INVESTIGATING\",\"notes\":\"Assigned to RPF unit\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INVESTIGATING"));

        // Super Admin can view overview and audit logs
        mockMvc.perform(get("/api/v1/admin/overview")
                        .with(user("admin@railconnect.demo").roles("SUPER_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registeredPassengers").isNumber());

        mockMvc.perform(get("/api/v1/admin/audit-logs")
                        .with(user("admin@railconnect.demo").roles("SUPER_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }
}
