package com.finledger.account;

import com.finledger.AbstractIntegrationTest;
import com.finledger.user.User;
import com.finledger.user.UserRepository;
import com.finledger.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@AutoConfigureMockMvc
public class AccountIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;


    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        accountRepository.deleteAll();
        if (!userRepository.existsById(1L)) {
            userRepository.save(new User("demo@finledger.com", "hash", UserRole.USER, "Demo User"));
        }
    }

    @Test
    void createAccount_shouldReturn201_whenRequestIsValid() throws Exception {

        mockMvc.perform(post("api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "currency": "EUR"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.currency").value("EUR"))
                .andExpect(jsonPath("$.balance").value(0))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

    }


    @Test
    void createAccount_shouldReturn400_whenCurrencyIsInvalid() throws Exception {
        mockMvc.perform(post("/api/v1/accounts").contentType(MediaType.APPLICATION_JSON).content(
                        """
                                {
                                 "currency": "eur"
                                 }
                                """))
                .andExpect(status().isBadRequest());


    }


    @Test
    void closeAccount_shouldReturn200AndThen422_whenClosedTwice() throws Exception {


    }


}
