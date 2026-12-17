package com.promoengine.promo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The context is shared between tests, so each test uses its own code. */
@SpringBootTest
@AutoConfigureMockMvc
class PromoCodeApiTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void createsAndReadsACodeIgnoringCase() throws Exception {
        create("save50", 10).andExpect(status().isCreated())
                .andExpect(header().string("Location", "/promo-codes/SAVE50"));

        mvc.perform(get("/promo-codes/Save50")).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("SAVE50"))
                .andExpect(jsonPath("$.currentRedemptions").value(0))
                .andExpect(jsonPath("$.remaining").value(10))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void rejectsADuplicateCode() throws Exception {
        create("DUP", 10);
        create("DUP", 99).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CODE_ALREADY_EXISTS"));
    }

    @Test
    void rejectsInvalidInput() throws Exception {
        create("BAD", 0).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_REQUEST"));
        create("has space", 5).andExpect(status().isBadRequest());
        postJson("/promo-codes", "not json").andExpect(status().isBadRequest());
        postJson("/promo-codes/ANY/redeem", "{\"userId\":\"u1\"}").andExpect(status().isBadRequest());
    }

    @Test
    void unknownCodeIsNotFound() throws Exception {
        mvc.perform(get("/promo-codes/NOPE")).andExpect(status().isNotFound());
        redeem("NOPE", "u1", "o1").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("CODE_NOT_FOUND"));
    }

    @Test
    void retryOfTheSameOrderReplaysEvenAfterTheCodeSoldOut() throws Exception {
        create("LAST", 1);
        redeem("LAST", "u1", "o1").andExpect(status().isCreated());
        redeem("LAST", "u2", "o2").andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CODE_EXHAUSTED"));
        redeem("LAST", "u1", "o1").andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value("o1"));
        redeem("LAST", "u1", "o9").andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ALREADY_REDEEMED"));
        mvc.perform(get("/promo-codes/LAST")).andExpect(jsonPath("$.remaining").value(0));
    }

    @Test
    void inactiveCodeCannotBeRedeemed() throws Exception {
        postJson("/promo-codes", "{\"code\":\"OFF\",\"maxRedemptions\":5,\"active\":false}")
                .andExpect(status().isCreated());
        redeem("OFF", "u1", "o1").andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CODE_INACTIVE"));
    }

    private ResultActions create(String code, int max) throws Exception {
        return postJson("/promo-codes", "{\"code\":\"%s\",\"maxRedemptions\":%d}".formatted(code, max));
    }

    private ResultActions redeem(String code, String userId, String orderId) throws Exception {
        return postJson("/promo-codes/" + code + "/redeem",
                "{\"userId\":\"%s\",\"orderId\":\"%s\"}".formatted(userId, orderId));
    }

    private ResultActions postJson(String url, String body) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
