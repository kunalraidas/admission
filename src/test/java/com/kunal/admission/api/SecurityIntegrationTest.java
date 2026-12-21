package com.kunal.admission.api;

import com.jayway.jsonpath.JsonPath;
import com.kunal.admission.util.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Boots the whole app against an in-memory H2 database and checks the
 * security rules end to end through the real JWT filter.
 */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JwtUtil jwtUtil;

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    @Test
    void coursesArePublic() throws Exception {
        mvc.perform(get("/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("MCA"));
    }

    @Test
    void adminEndpointNeedsAToken() throws Exception {
        mvc.perform(get("/admin/applications"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void invalidTokenIsRejectedWith401() throws Exception {
        mvc.perform(get("/admin/applications").header("Authorization", bearer("not-a-jwt")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void applicantCannotUseAdminEndpoints() throws Exception {
        String token = jwtUtil.generateToken("someone@example.com", "APPLICANT");
        mvc.perform(get("/admin/applications").header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    void applicantCannotOpenStudentDashboard() throws Exception {
        String token = jwtUtil.generateToken("someone@example.com", "APPLICANT");
        mvc.perform(get("/erp/dashboard").header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    void seededAdminCanLogInAndListApplications() throws Exception {
        String body = mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@test.local\",\"password\":\"admin-test-password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(body, "$.token");

        mvc.perform(get("/admin/applications").header("Authorization", bearer(token)))
                .andExpect(status().isOk());
    }

    @Test
    void registerThenLoginAsApplicant() throws Exception {
        mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Ravi Kumar","email":"ravi.it@example.com","password":"secret123",
                                 "phone":"9876543210","courseInterested":"MCA"}
                                """))
                .andExpect(status().isCreated());

        mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ravi.it@example.com\",\"password\":\"secret123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("APPLICANT"));

        mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ravi.it@example.com\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registerValidatesInput() throws Exception {
        mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"email\":\"not-an-email\",\"password\":\"1\",\"phone\":\"12\",\"courseInterested\":\"\"}"))
                .andExpect(status().isBadRequest());
    }
}
