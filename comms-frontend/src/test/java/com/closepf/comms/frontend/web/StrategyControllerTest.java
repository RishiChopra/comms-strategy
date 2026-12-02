package com.closepf.comms.frontend.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;

/** Starts the whole app on a free port with the real YAML and asks for the page, as a browser would. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class StrategyControllerTest {

    @Autowired
    Environment environment;

    private HttpResponse<String> get(String path) throws Exception {
        return send(HttpRequest.newBuilder(uri(path)).build());
    }

    private HttpResponse<String> post(String path) throws Exception {
        return send(HttpRequest.newBuilder(uri(path)).POST(HttpRequest.BodyPublishers.noBody()).build());
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + environment.getProperty("local.server.port") + path);
    }

    private static HttpResponse<String> send(HttpRequest request) throws Exception {
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static void assertContainsAll(String body, String... expected) {
        for (String text : expected) {
            assertTrue(body.contains(text), () -> "page should contain '" + text + "' but was: " + body);
        }
    }

    @Test
    void theStrategyPageShowsEveryStrategyWithItsCommunicationsAndTheNotice() throws Exception {
        var response = get("/strategies");

        assertEquals(200, response.statusCode());
        assertContainsAll(response.body(), "pl-representation", "pl-technical-default", "pl-no-dd-mandate",
                "scenario: REPRESENTATION", "REP-1", "PL_REP_2", "LETTER", "placeholders");
    }

    @Test
    void theRootPageIsTheStrategyPage() throws Exception {
        assertEquals(get("/strategies").body(), get("/").body());
    }

    @Test
    void theStylesheetIsServed() throws Exception {
        assertEquals(200, get("/css/application.css").statusCode());
    }

    @Test
    void theSimulationPageListsTheSampleLoansAndLoadsHtmx() throws Exception {
        var response = get("/simulation");

        assertEquals(200, response.statusCode());
        assertContainsAll(response.body(), "1001/01", "1003/02", "AUTOMATED_UNPAIDS", "htmx.min.js");
        assertEquals(200, get("/webjars/htmx.org/dist/htmx.min.js").statusCode());
    }

    @Test
    void runningTheSimulationReturnsOneRowPerSampleLoanWithEachKindOfOutcome() throws Exception {
        var response = post("/simulation/run");

        assertEquals(200, response.statusCode());
        assertContainsAll(response.body(), "Planned", "Skipped", "No strategy",
                "pl-representation", "loan is paid off", "no strategy matches", "already planned for anchor date");
    }
}
