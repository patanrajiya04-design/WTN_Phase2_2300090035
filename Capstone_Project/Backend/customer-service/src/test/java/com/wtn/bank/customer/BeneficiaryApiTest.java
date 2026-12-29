package com.wtn.bank.customer;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class BeneficiaryApiTest {

    @Autowired MockMvc mvc;
    @MockitoBean AccountClient accounts;

    private static RequestPostProcessor customer(long id) {
        return jwt().jwt(t -> t.subject("user" + id).claim("userId", id).claim("role", "CUSTOMER"))
                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"));
    }

    @Test
    void addListAndOnlyTheOwnerCanDelete() throws Exception {
        when(accounts.lookup(anyString(), eq("100000000002")))
                .thenReturn(new AccountClient.AccountInfo("100000000002", "ravi", "ACTIVE"));
        String location = mvc.perform(post("/beneficiaries").with(customer(1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"Ravi\",\"accountNumber\":\"100000000002\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.holderName").value("ravi"))
                .andReturn().getResponse().getContentAsString();
        String id = location.replaceAll(".*\"id\":(\\d+).*", "$1");

        mvc.perform(get("/beneficiaries").with(customer(1))).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(delete("/beneficiaries/" + id).with(customer(2))).andExpect(status().isNotFound());
        mvc.perform(delete("/beneficiaries/" + id).with(customer(1))).andExpect(status().isNoContent());
    }
}
