package com.wtn.bank.account;

import com.wtn.bank.common.MoneyEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AccountApiTest {

    private static final String A = "100000000001", B = "100000000002";
    private static final String KEY = "banking-practice-internal-key";

    @Autowired MockMvc mvc;
    @Autowired AccountService service;
    @Autowired AccountRepository accounts;
    @Autowired OperationRepository operations;
    @MockitoBean KafkaTemplate<String, String> kafka;

    @BeforeEach
    void twoAccounts() {
        operations.deleteAll();
        accounts.deleteAll();
        Account a = new Account(A, 1L, "asha", Account.Type.SAVINGS);
        a.credit(new BigDecimal("8000.00"));
        accounts.save(a);
        accounts.save(new Account(B, 2L, "ravi", Account.Type.SAVINGS));
        clearInvocations(kafka);
    }

    private static RequestPostProcessor customer(long id) {
        return jwt().jwt(t -> t.subject("user" + id).claim("userId", id).claim("role", "CUSTOMER"))
                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"));
    }

    private String command(String reference, long customerId, String from, String to, String amount) {
        return """
                {"reference":"%s","customerId":%d,"fromAccount":"%s","toAccount":"%s","amount":%s}"""
                .formatted(reference, customerId, from, to, amount);
    }

    private BigDecimal balance(String number) {
        return accounts.findById(number).orElseThrow().getBalance();
    }

    @Test
    void transfersFiveThousandAndPublishesOneEvent() {
        service.transfer("TXN1", 1L, A, B, new BigDecimal("5000.00"), "rent");
        assertEquals(new BigDecimal("3000.00"), balance(A));
        assertEquals(new BigDecimal("5000.00"), balance(B));
        verify(kafka, times(1)).send(eq(MoneyEvent.TOPIC), eq("TXN1"), contains("5000"));
    }

    @Test
    void sameReferenceMovesMoneyOnlyOnce() {
        service.transfer("TXN2", 1L, A, B, new BigDecimal("5000.00"), null);
        service.transfer("TXN2", 1L, A, B, new BigDecimal("5000.00"), null);
        assertEquals(new BigDecimal("3000.00"), balance(A));
    }

    @Test
    void insufficientBalanceChangesNothingAndPublishesNothing() throws Exception {
        mvc.perform(post("/internal/transfers").header("X-Internal-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON).content(command("TXN3", 1, A, B, "9000")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Insufficient balance"));
        assertEquals(new BigDecimal("8000.00"), balance(A));
        verifyNoInteractions(kafka);
    }

    @Test
    void cannotSendFromSomeoneElsesAccount() throws Exception {
        mvc.perform(post("/internal/transfers").header("X-Internal-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON).content(command("TXN4", 2, A, B, "10")))
                .andExpect(status().isForbidden());
    }

    @Test
    void internalEndpointRejectsACustomerTokenWithoutTheKey() throws Exception {
        mvc.perform(post("/internal/transfers").with(customer(1))
                        .contentType(MediaType.APPLICATION_JSON).content(command("TXN5", 1, A, B, "10")))
                .andExpect(status().isForbidden());
    }

    @Test
    void concurrentTransfersNeverOverdraw() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(4);
        List<Callable<Void>> calls = java.util.stream.IntStream.range(0, 4).<Callable<Void>>mapToObj(i -> () -> {
            service.transfer("PAR" + i, 1L, A, B, new BigDecimal("3000.00"), null);
            return null;
        }).toList();
        pool.invokeAll(calls);
        pool.shutdown();
        assertEquals(new BigDecimal("2000.00"), balance(A));   // only two of the four could be paid
        assertEquals(new BigDecimal("6000.00"), balance(B));
    }

    @Test
    void customersCannotSeeOthersBalanceOrAdminData() throws Exception {
        mvc.perform(get("/accounts/" + A + "/balance").with(customer(1))).andExpect(status().isOk());
        mvc.perform(get("/accounts/" + A + "/balance").with(customer(2))).andExpect(status().isNotFound());
        mvc.perform(get("/accounts/admin/all").with(customer(1))).andExpect(status().isForbidden());
        mvc.perform(get("/accounts")).andExpect(status().isUnauthorized());
    }

    @Test
    void depositAndWithdrawValidateTheAmount() throws Exception {
        mvc.perform(post("/accounts/" + A + "/deposit").with(customer(1))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":-5}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/accounts/" + A + "/withdraw").with(customer(1))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":1000}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(7000.00));
    }

    @Test
    void frozenAccountCannotPay() throws Exception {
        mvc.perform(put("/accounts/" + A + "/status")
                        .with(jwt().jwt(t -> t.subject("admin").claim("userId", 99).claim("role", "ADMIN"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"FROZEN\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/accounts/" + A + "/withdraw").with(customer(1))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":10}"))
                .andExpect(status().isBadRequest());
    }
}
