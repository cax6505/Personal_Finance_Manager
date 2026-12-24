package com.financemanager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Runs requests through security, controllers, services and an in-memory database. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    private MockHttpSession alice;
    private MockHttpSession bob;

    @BeforeEach
    void logInTwoUsers() throws Exception {
        alice = registerAndLogin();
        bob = registerAndLogin();
    }

    @Test
    void sessionIsRequiredAndEndsAtLogout() throws Exception {
        mvc.perform(get("/api/categories")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Please log in first"));
        send(alice, get("/api/categories"), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.categories", hasSize(7)));
        send(alice, post("/api/auth/logout"), null).andExpect(status().isOk());
        assertThat(alice.isInvalid()).isTrue();
        mvc.perform(post("/api/auth/logout")).andExpect(status().isUnauthorized());
    }

    @Test
    void badCredentialsAndBadRegistrationsAreRejected() throws Exception {
        send(null, post("/api/auth/login"), "{'username':'nobody@example.com','password':'password123'}")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid username or password"));
        send(null, post("/api/auth/register"),
                "{'username':'not-an-email','password':'password123','fullName':'A','phoneNumber':'+1234567890'}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Username must be a valid email address"));
    }

    @Test
    void transactionsCanBeCreatedFilteredUpdatedAndDeleted() throws Exception {
        int salary = create(alice, "/api/transactions",
                "{'amount':5000,'date':'2024-01-15','category':'Salary','description':'January'}");
        create(alice, "/api/transactions", "{'amount':400.5,'date':'2024-01-17','category':'Food'}");

        send(alice, get("/api/transactions"), null)
                .andExpect(jsonPath("$.transactions", hasSize(2)))
                .andExpect(jsonPath("$.transactions[0].category").value("Food")); // newest first
        send(alice, get("/api/transactions?type=INCOME"), null).andExpect(jsonPath("$.transactions", hasSize(1)));
        send(alice, get("/api/transactions?category=Food"), null).andExpect(jsonPath("$.transactions", hasSize(1)));
        send(alice, get("/api/transactions?startDate=2024-01-16&endDate=2024-01-31"), null)
                .andExpect(jsonPath("$.transactions", hasSize(1)));

        send(alice, put("/api/transactions/" + salary), "{'amount':6000,'date':'2024-02-01'}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(6000.00))
                .andExpect(jsonPath("$.date").value("2024-01-15"));
        send(alice, delete("/api/transactions/" + salary), null).andExpect(status().isOk());
        send(alice, delete("/api/transactions/" + salary), null).andExpect(status().isNotFound());
    }

    @Test
    void customCategoryLifecycle() throws Exception {
        send(alice, post("/api/categories"), "{'name':'Side Gig','type':'INCOME'}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isCustom").value(true));
        send(alice, post("/api/categories"), "{'name':'side gig','type':'INCOME'}").andExpect(status().isConflict());
        send(bob, get("/api/categories"), null).andExpect(jsonPath("$.categories", hasSize(7)));

        int used = create(alice, "/api/transactions", "{'amount':5,'date':'2024-01-15','category':'Side Gig'}");
        send(alice, delete("/api/categories/Side Gig"), null).andExpect(status().isBadRequest());
        send(alice, delete("/api/transactions/" + used), null).andExpect(status().isOk());
        send(alice, delete("/api/categories/Side Gig"), null).andExpect(status().isOk());
        send(alice, delete("/api/categories/Food"), null).andExpect(status().isForbidden());
    }

    @Test
    void goalsAndReportsFollowTransactions() throws Exception {
        create(alice, "/api/transactions", "{'amount':1500,'date':'2024-01-15','category':'Salary'}");
        int food = create(alice, "/api/transactions", "{'amount':500,'date':'2024-01-16','category':'Food'}");
        int goal = create(alice, "/api/goals",
                "{'goalName':'Fund','targetAmount':5000,'targetDate':'2999-01-01','startDate':'2024-01-01'}");

        send(alice, get("/api/goals/" + goal), null)
                .andExpect(jsonPath("$.currentProgress").value(1000.00))
                .andExpect(jsonPath("$.progressPercentage").value(20.0))
                .andExpect(jsonPath("$.remainingAmount").value(4000.00));
        send(alice, get("/api/reports/monthly/2024/1"), null)
                .andExpect(jsonPath("$.totalIncome.Salary").value(1500.00))
                .andExpect(jsonPath("$.totalExpenses.Food").value(500.00))
                .andExpect(jsonPath("$.netSavings").value(1000.00));

        send(alice, delete("/api/transactions/" + food), null).andExpect(status().isOk());

        send(alice, get("/api/goals"), null).andExpect(jsonPath("$.goals[0].currentProgress").value(1500.00));
        send(alice, get("/api/reports/yearly/2024"), null).andExpect(jsonPath("$.netSavings").value(1500.00));
        send(alice, put("/api/goals/" + goal), "{'targetAmount':3000}")
                .andExpect(jsonPath("$.progressPercentage").value(50.0));
        send(alice, delete("/api/goals/" + goal), null).andExpect(status().isOk());
    }

    @Test
    void usersCannotTouchEachOthersData() throws Exception {
        int transaction = create(alice, "/api/transactions", "{'amount':5,'date':'2024-01-15','category':'Food'}");
        int goal = create(alice, "/api/goals", "{'goalName':'G','targetAmount':5,'targetDate':'2999-01-01'}");

        send(bob, put("/api/transactions/" + transaction), "{'amount':1}").andExpect(status().isForbidden());
        send(bob, delete("/api/transactions/" + transaction), null).andExpect(status().isForbidden());
        send(bob, get("/api/goals/" + goal), null).andExpect(status().isForbidden());
        send(bob, delete("/api/goals/" + goal), null).andExpect(status().isForbidden());
        send(bob, get("/api/transactions"), null).andExpect(jsonPath("$.transactions", hasSize(0)));
        send(bob, get("/api/reports/yearly/2024"), null).andExpect(jsonPath("$.netSavings").value(0));
    }

    @Test
    void malformedInputGetsClearMessages() throws Exception {
        expectBadRequest(post("/api/transactions"), "{'amount':1,'date':'15-01-2024','category':'Food'}", "YYYY-MM-DD");
        expectBadRequest(post("/api/transactions"), "{'amount':0,'date':'2024-01-15','category':'Food'}", "greater than zero");
        expectBadRequest(post("/api/transactions"), "not json", "not valid JSON");
        expectBadRequest(post("/api/categories"), "{'name':'X','type':'OTHER'}", "INCOME, EXPENSE");
        expectBadRequest(get("/api/transactions?startDate=yesterday"), null, "startDate");
        expectBadRequest(get("/api/goals/abc"), null, "expected a number");
        expectBadRequest(get("/api/reports/monthly/2024/13"), null, "Month must be between 1 and 12");
        send(alice, get("/api/unknown"), null).andExpect(status().isNotFound());
        send(alice, patch("/api/goals"), null).andExpect(status().isMethodNotAllowed());
    }

    private void expectBadRequest(MockHttpServletRequestBuilder request, String json, String message) throws Exception {
        send(alice, request, json).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString(message)));
    }

    private MockHttpSession registerAndLogin() throws Exception {
        String credentials = "'username':'" + UUID.randomUUID() + "@example.com','password':'password123'";
        send(null, post("/api/auth/register"),
                "{" + credentials + ",'fullName':'Test User','phoneNumber':'+1234567890'}")
                .andExpect(status().isCreated());
        return (MockHttpSession) send(null, post("/api/auth/login"), "{" + credentials + "}")
                .andExpect(status().isOk()).andReturn().getRequest().getSession(false);
    }

    private int create(MockHttpSession session, String url, String json) throws Exception {
        String body = send(session, post(url), json).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    /** Sends a request; single quotes in the JSON become double quotes to keep the tests readable. */
    private ResultActions send(MockHttpSession session, MockHttpServletRequestBuilder request, String json)
            throws Exception {
        if (session != null) {
            request.session(session);
        }
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.replace('\'', '"'));
        }
        return mvc.perform(request);
    }
}
