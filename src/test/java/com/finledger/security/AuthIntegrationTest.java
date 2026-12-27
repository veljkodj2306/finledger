package com.finledger.security;


import com.finledger.AbstractIntegrationTest;
import com.finledger.account.AccountRepository;
import com.finledger.transaction.TransactionRepository;
import com.finledger.user.UserRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@AutoConfigureMockMvc
class AuthIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @BeforeEach
    void setUp() {
        transactionRepository.deleteAll();
        accountRepository.deleteAll();
        userRepository.deleteAll();
    }


    @Test
    void registerAndLogin_shouldReturn201And200WithJwtToken() throws Exception {

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "email": "ana@finledger.com",
                                "password":"StrongPass123",
                                "fullName":"Ana Petrovic"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresInSeconds").value(900));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "email": "ana@finledger.com",
                                "password":"StrongPass123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresInSeconds").value(900));

    }


    @Test
    void register_shouldReturn409_whenEmailAlreadyExists() throws Exception {

        registerAndGetToken("ana@finledger.com", "StrongPass123", "Ana Petrovic");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                 "email": "AnA@finledger.com",
                                 "password":"StrongPass123",
                                 "fullName":"Ana Petrovic"
                                }
                                """))
                .andExpect(status().isConflict());

    }


    @Test
    void register_shouldReturn400_whenRequestIsInvalid() throws Exception {

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "email": "AnA bad mail",
                                "password":"StrongPass123",
                                "fullName":"Ana Petrovic"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());


        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "email": "AnA@finledger.com",
                                "password":"123",
                                "fullName":"Ana Petrovic"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());

    }


    @Test
    void login_shouldReturn401_whenPasswordIsWrong() throws Exception {

        registerAndGetToken("ana@finledger.com", "StrongPass123", "Ana Petrovic");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "email": "ana@finledger.com",
                                "password":"StrongPass124"
                                }
                                """))
                .andExpect(status().isUnauthorized());

    }


    @Test
    void protectedEndpoint_shouldReturn401_whenTokenIsMissingOrInvalid() throws Exception {


        mockMvc.perform(get("/api/v1/accounts"))
                .andExpect(status().isUnauthorized());


        mockMvc.perform(get("/api/v1/accounts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid"))
                .andExpect(status().isUnauthorized());

    }


    @Test
    void accounts_shouldBeIsolatedBetweenUsers() throws Exception {


        String accessToken1 = registerAndGetToken("ana@finledger.com", "StrongPass123", "Ana Petrovic");
        String accessToken2 = registerAndGetToken("marko@finledger.com", "StrongPass1234", "Marko Markovic");


        String body = mockMvc.perform(post("/api/v1/accounts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "currency":"EUR"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Number accountId = JsonPath.read(body, "$.id");

        mockMvc.perform(get("/api/v1/accounts/" + accountId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken1))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/accounts/" + accountId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken2))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/v1/accounts/" + accountId + "/close")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken2))
                .andExpect(status().isNotFound());


    }

    private String registerAndGetToken(String email, String password, String fullName) throws Exception {

        String responseBody = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "email": "%s",
                                "password":"%s",
                                "fullName":"%s"
                                }
                                
                                """.formatted(email, password, fullName)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(responseBody, "$.accessToken");


    }

}
