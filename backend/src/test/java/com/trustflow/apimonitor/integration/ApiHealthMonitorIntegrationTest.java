package com.trustflow.apimonitor.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trustflow.apimonitor.dto.auth.LoginRequest;
import com.trustflow.apimonitor.dto.auth.RegisterRequest;
import com.trustflow.apimonitor.dto.incident.IncidentStatusUpdateRequest;
import com.trustflow.apimonitor.dto.metric.MetricIngestionRequest;
import com.trustflow.apimonitor.dto.service.ServiceRequest;
import com.trustflow.apimonitor.dto.threshold.ThresholdRequest;
import com.trustflow.apimonitor.dto.user.UpdateUserRoleRequest;
import com.trustflow.apimonitor.entity.EnvironmentType;
import com.trustflow.apimonitor.entity.IncidentStatus;
import com.trustflow.apimonitor.entity.Role;
import com.trustflow.apimonitor.entity.User;
import com.trustflow.apimonitor.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiHealthMonitorIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User adminUser;

    @BeforeEach
    void ensureAdmin() {
        adminUser = userRepository.findByEmailIgnoreCase("admin-it@trustflow.io")
            .orElseGet(() -> userRepository.save(User.builder()
                .fullName("Integration Admin")
                .email("admin-it@trustflow.io")
                .passwordHash(passwordEncoder.encode("Admin@12345"))
                .role(Role.ADMIN)
                .active(true)
                .build()));
    }

    @Test
    void fullFlow_authRbacServiceMetricsIncidentThresholdsAndUserManagement() throws Exception {
        // 1. Unauthenticated request is rejected with 401
        mockMvc.perform(get("/api/dashboard/overview"))
            .andExpect(status().isUnauthorized());

        // 2. Register regular USER
        RegisterRequest reg = new RegisterRequest("Test Viewer", "viewer-it@trustflow.io", "Viewer@12345");
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reg)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.user.role").value("USER"));

        // 3. Login as USER via HttpOnly cookie
        MvcResult userLoginRes = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest("viewer-it@trustflow.io", "Viewer@12345"))))
            .andExpect(status().isOk())
            .andExpect(cookie().exists("trustflow_auth_token"))
            .andReturn();
        Cookie userCookie = userLoginRes.getResponse().getCookie("trustflow_auth_token");
        assertThat(userCookie).isNotNull();

        // 4. USER cannot create services, update thresholds, or view users (403 Forbidden)
        ServiceRequest svcReq = new ServiceRequest("Billing API", "https://api.trustflow.io/billing", EnvironmentType.PRODUCTION, "Core billing");
        mockMvc.perform(post("/api/services")
                .cookie(userCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(svcReq)))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/users").cookie(userCookie))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/thresholds").cookie(userCookie))
            .andExpect(status().isForbidden());

        // 5. Login as ADMIN
        MvcResult adminLoginRes = mockMvc.perform(post("/api/auth/login")
                .header("X-Include-Token", "true")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest("admin-it@trustflow.io", "Admin@12345"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andReturn();

        JsonNode adminJson = objectMapper.readTree(adminLoginRes.getResponse().getContentAsString());
        String adminToken = adminJson.get("token").asText();

        // 6. ADMIN creates a monitored service
        MvcResult createSvcRes = mockMvc.perform(post("/api/services")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(svcReq)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("Billing API"))
            .andReturn();

        long serviceId = objectMapper.readTree(createSvcRes.getResponse().getContentAsString()).get("id").asLong();

        // 7. Ingest high-risk metrics -> calculates risk score & auto-generates incident
        MetricIngestionRequest badMetric = new MetricIngestionRequest(820.0, 92.0, 7.5, 6.2, 500L, true, null);
        MvcResult metricRes = mockMvc.perform(post("/api/metrics/" + serviceId)
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(badMetric)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.calculatedRiskScore").value(100))
            .andExpect(jsonPath("$.healthStatus").value("CRITICAL"))
            .andExpect(jsonPath("$.generatedIncidentId").isNumber())
            .andReturn();

        long incidentId = objectMapper.readTree(metricRes.getResponse().getContentAsString()).get("generatedIncidentId").asLong();

        // 8. USER can view incident details and dashboard overview
        mockMvc.perform(get("/api/incidents/" + incidentId).cookie(userCookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("OPEN"))
            .andExpect(jsonPath("$.evidences").isNotEmpty());

        mockMvc.perform(get("/api/dashboard/overview").cookie(userCookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalServices").isNumber())
            .andExpect(jsonPath("$.openIncidents").isNumber());

        // 9. USER cannot update incident status; ADMIN can mark INVESTIGATING and RESOLVED
        mockMvc.perform(put("/api/incidents/" + incidentId + "/status")
                .cookie(userCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new IncidentStatusUpdateRequest(IncidentStatus.INVESTIGATING))))
            .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/incidents/" + incidentId + "/status")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new IncidentStatusUpdateRequest(IncidentStatus.INVESTIGATING))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("INVESTIGATING"));

        // 10. ADMIN cannot change their own role
        mockMvc.perform(put("/api/users/" + adminUser.getId() + "/role")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new UpdateUserRoleRequest(Role.USER))))
            .andExpect(status().isBadRequest());

        // 11. Threshold weight validation (sum != 100 rejected)
        ThresholdRequest badThreshold = new ThresholdRequest("Bad Weights", 500.0, 80.0, 5.0, 5.0, 50, 50, 50, 50, 50, 90, false);
        mockMvc.perform(post("/api/thresholds")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(badThreshold)))
            .andExpect(status().isBadRequest());
    }
}
