package com.restro.reservation;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class ReservationApiTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void reservingAnUnavailableTableIsAConflict() throws Exception {
        reserve(1, 18).andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
        reserve(1, 18).andExpect(status().isConflict()).andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void reservingAnUnknownTableIsNotFound() throws Exception {
        reserve(99, 18).andExpect(status().isNotFound()).andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void reservingWithoutAValidWindowIsABadRequest() throws Exception {
        post("/api/reservations", "{\"tableId\":1,\"partyName\":\"A\"}").andExpect(status().isBadRequest());
        post("/api/reservations", "{\"tableId\":1,\"partyName\":\"A\",\"startTime\":\"2030-01-01T19:00:00Z\","
                + "\"endTime\":\"2030-01-01T18:00:00Z\"}").andExpect(status().isBadRequest());
    }

    @Test
    void pagesStartAtOneAndNeverSkipOrFail() throws Exception {
        for (int hour = 10; hour < 15; hour++) {
            reserve(1, hour);
        }
        page(1, 2).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].startTime").value("2030-01-01T10:00:00Z"));
        page(2, 2).andExpect(jsonPath("$[0].startTime").value("2030-01-01T12:00:00Z"));
        page(3, 2).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].startTime").value("2030-01-01T14:00:00Z"));
        page(4, 2).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        page(Integer.MAX_VALUE, 100).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void invalidPagingIsABadRequest() throws Exception {
        page(0, 10).andExpect(status().isBadRequest());
        page(1, 0).andExpect(status().isBadRequest());
    }

    private ResultActions reserve(long tableId, int hour) throws Exception {
        return post("/api/reservations", ("{\"tableId\":%d,\"partyName\":\"A\",\"startTime\":\"2030-01-01T%02d:00:00Z\","
                + "\"endTime\":\"2030-01-01T%02d:00:00Z\"}").formatted(tableId, hour, hour + 1));
    }

    private ResultActions page(int page, int size) throws Exception {
        return mvc.perform(get("/api/reservations?page=" + page + "&size=" + size));
    }

    private ResultActions post(String url, String body) throws Exception {
        return mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
