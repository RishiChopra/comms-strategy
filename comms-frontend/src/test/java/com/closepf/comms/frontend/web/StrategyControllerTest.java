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
        URI uri = URI.create("http://localhost:" + environment.getProperty("local.server.port") + path);
        return HttpClient.newHttpClient().send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void theStrategyPageShowsEveryStrategyWithItsCommunicationsAndTheNotice() throws Exception {
        var response = get("/strategies");

        assertEquals(200, response.statusCode());
        for (String expected : new String[] {
                "pl-representation", "pl-technical-default", "pl-no-dd-mandate",
                "scenario: REPRESENTATION", "REP-1", "PL_REP_2", "LETTER", "placeholders"}) {
            assertTrue(response.body().contains(expected), () -> "page should contain '" + expected + "' but was: " + response.body());
        }
    }

    @Test
    void theRootPageIsTheStrategyPage() throws Exception {
        assertEquals(get("/strategies").body(), get("/").body());
    }

    @Test
    void theStylesheetIsServed() throws Exception {
        assertEquals(200, get("/css/application.css").statusCode());
    }
}
