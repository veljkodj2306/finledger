package com.finledger.transaction;


import com.finledger.AbstractIntegrationTest;
import com.finledger.account.Account;
import com.finledger.account.AccountRepository;
import com.finledger.category.Category;
import com.finledger.category.CategoryRepository;
import com.finledger.category.CategoryType;
import com.finledger.security.JwtService;
import com.finledger.user.User;
import com.finledger.user.UserRepository;
import com.finledger.user.UserRole;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class TransactionIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;


    private User ana;

    private String anaToken;

    private Account anaAccount;

    private Category salaryCategory;

    private Category foodCategory;

    @BeforeEach
    void setUp() {
        transactionRepository.deleteAll();
        accountRepository.deleteAll();
        categoryRepository.deleteAll();
        userRepository.deleteAll();

        ana = userRepository.save(new User("ana@finledger.com", "hash", UserRole.USER, "Ana Petrovic"));
        anaToken = jwtService.generateAccessToken(ana);
        anaAccount = accountRepository.save(new Account(ana, "FL-ANA-0000000001", "EUR"));

        salaryCategory = categoryRepository.save(new Category("Salary", CategoryType.INCOME));
        foodCategory = categoryRepository.save(new Category("Food", CategoryType.EXPENSE));

    }

    @Test
    void deposit_shouldReturn201AndUpdateAccountBalance_whenRequestIsValid() throws Exception {
        mockMvc.perform(post("/api/v1/transactions/deposit")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "accountId": %d,
                                "amount": 250.00,
                                "categoryId": %d,
                                "description": "Monthly salary"
                                }
                                """.formatted(anaAccount.getId(), salaryCategory.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.type").value("DEPOSIT"))
                .andExpect(jsonPath("$.fromAccountId").isEmpty())
                .andExpect(jsonPath("$.toAccountId").value(anaAccount.getId()))
                .andExpect(jsonPath("$.categoryId").value(salaryCategory.getId()))
                .andExpect(jsonPath("$.amount").value(250.00));

        Account updatedAccount = accountRepository.findByIdAndUserId(anaAccount.getId(), ana.getId()).orElseThrow();
        assertThat(updatedAccount.getBalance()).isEqualByComparingTo("250.00");

    }

    @Test
    void deposit_shouldReturn422_whenCategoryTypeIsExpense() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/deposit")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "accountId": %d,
                                "amount":250.00,
                                "categoryId": %d,
                                "description":"Food"
                                }""".formatted(anaAccount.getId(), foodCategory.getId())))
                .andExpect(status().isUnprocessableContent());


        Account unchangedAccount = accountRepository.findById(anaAccount.getId()).orElseThrow();
        assertThat(unchangedAccount.getBalance()).isEqualByComparingTo("0.00");
        assertThat(transactionRepository.count()).isZero();
    }


    @Test
    void withdraw_shouldReturn201AndThen422_whenInsufficientFunds() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/deposit")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "accountId":%d,
                                "amount": 100.00,
                                "categoryId":%d,
                                "description": "Salary"
                                }""".formatted(anaAccount.getId(), salaryCategory.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.type").value("DEPOSIT"))
                .andExpect(jsonPath("$.fromAccountId").isEmpty())
                .andExpect(jsonPath("$.toAccountId").value(anaAccount.getId()))
                .andExpect(jsonPath("$.categoryId").value(salaryCategory.getId()))
                .andExpect(jsonPath("$.amount").value(100.00));

        mockMvc.perform(post("/api/v1/transactions/withdrawal")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "accountId":%d,
                                "amount": 60.00,
                                "categoryId":%d,
                                "description": "Food"
                                }""".formatted(anaAccount.getId(), foodCategory.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.type").value("WITHDRAWAL"))
                .andExpect(jsonPath("$.fromAccountId").value(anaAccount.getId()))
                .andExpect(jsonPath("$.toAccountId").isEmpty())
                .andExpect(jsonPath("$.categoryId").value(foodCategory.getId()))
                .andExpect(jsonPath("$.amount").value(60.00));


        mockMvc.perform(post("/api/v1/transactions/withdrawal")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "accountId":%d,
                                "amount": 50.00,
                                "categoryId": %d,
                                "description": "Food"
                                }""".formatted(anaAccount.getId(), foodCategory.getId())))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("Insufficient funds"));

        Account updatedAccount = accountRepository.findByIdAndUserId(anaAccount.getId(), ana.getId()).orElseThrow();
        assertThat(updatedAccount.getBalance()).isEqualByComparingTo("40.00");
        assertThat(transactionRepository.count()).isEqualTo(2);

    }

    @Test
    void findAll_shouldFilterByTypeCategoryAndAmountRange_andPaginate() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/deposit")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "accountId":%d,
                                "amount": 300.00,
                                "categoryId":%d,
                                "description": "Salary"
                                }""".formatted(anaAccount.getId(), salaryCategory.getId())))
                .andExpect(status().isCreated());


        mockMvc.perform(post("/api/v1/transactions/withdrawal")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "accountId":%d,
                                "amount": 30.00,
                                "categoryId": null,
                                "description": "Food"
                                }""".formatted(anaAccount.getId())))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/transactions/withdrawal")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "accountId":%d,
                                "amount": 50.00,
                                "categoryId": %d,
                                "description": "Food"
                                }""".formatted(anaAccount.getId(), foodCategory.getId())))
                .andExpect(status().isCreated());


        mockMvc.perform(post("/api/v1/transactions/withdrawal")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "accountId":%d,
                                "amount": 120.00,
                                "categoryId":%d,
                                "description": "Food"
                                }""".formatted(anaAccount.getId(), foodCategory.getId())))
                .andExpect(status().isCreated());


        mockMvc.perform(post("/api/v1/transactions/withdrawal")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "accountId":%d,
                                "amount": 80.00,
                                "categoryId":%d,
                                "description": "Food"
                                }""".formatted(anaAccount.getId(), foodCategory.getId())))
                .andExpect(status().isCreated());


        mockMvc.perform(get("/api/v1/transactions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + anaToken)
                        .param("categoryId", foodCategory.getId().toString())
                        .param("type", "WITHDRAWAL")
                        .param("minAmount", "20")
                        .param("maxAmount", "100")
                        .param("page", "0")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].amount").value(80.00))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.last").value(false));


    }

    @Test
    void transactions_shouldBeIsolatedBetweenUsers_withAndWithoutFilters() throws Exception {
        User petar = userRepository.save(new User("petar@finledger.com", "hash", UserRole.USER, "Petar Petrovic"));
        String petarToken = jwtService.generateAccessToken(petar);
        Account petarAccount = accountRepository.save(new Account(petar, "FL-PETAR-0000000001", "EUR"));


        String responseBody = mockMvc.perform(post("/api/v1/transactions/deposit")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "accountId":%d,
                                "amount": 300.00,
                                "categoryId":%d,
                                "description": "Salary"
                                }""".formatted(anaAccount.getId(), salaryCategory.getId())))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long anaTransactionId = ((Number) JsonPath.read(responseBody, "$.id")).longValue();

        mockMvc.perform(post("/api/v1/transactions/withdrawal")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "accountId":%d,
                                "amount": 80.00,
                                "categoryId":%d,
                                "description": "Food"
                                }""".formatted(anaAccount.getId(), foodCategory.getId())))
                .andExpect(status().isCreated());


        mockMvc.perform(post("/api/v1/transactions/deposit")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + petarToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "accountId":%d,
                                "amount": 300.00,
                                "categoryId":%d,
                                "description": "Salary"
                                }""".formatted(petarAccount.getId(), salaryCategory.getId())))
                .andExpect(status().isCreated());


        mockMvc.perform(get("/api/v1/transactions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + petarToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].toAccountId").value(petarAccount.getId()));


        mockMvc.perform(get("/api/v1/transactions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + petarToken)
                        .param("type", "DEPOSIT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));


        mockMvc.perform(get("/api/v1/transactions/" + anaTransactionId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + petarToken))
                .andExpect(status().isNotFound());

    }


}
