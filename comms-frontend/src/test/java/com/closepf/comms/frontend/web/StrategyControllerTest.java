package com.closepf.comms.frontend.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

    /** Posts what a browser posts for the loan form: one {@code loans[n].field=value} per input. */
    private HttpResponse<String> post(String path, String... loanFields) throws Exception {
        String body = String.join("&", loanFields);
        return send(HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build());
    }

    /** The fields of one loan row, in the order the page has them. */
    private static String[] loan(int row, String number, String suffix, String anchorDate, String origin, String scenario, String status) {
        String p = "loans%5B" + row + "%5D.";
        return new String[] {p + "loanNumber=" + number, p + "loanSuffix=" + suffix, p + "anchorDate=" + anchorDate,
                p + "origin=" + origin, p + "context=PL", p + "scenario=" + scenario, p + "customerType=DIGITAL", p + "loanStatus=" + status};
    }

    private static String[] join(String[]... parts) {
        return java.util.Arrays.stream(parts).flatMap(java.util.Arrays::stream).toArray(String[]::new);
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + environment.getProperty("local.server.port") + path);
    }

    /** One client for the whole test. */
    private final HttpClient client = HttpClient.newBuilder().cookieHandler(new java.net.CookieManager()).build();

    private HttpResponse<String> send(HttpRequest request) throws Exception {
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static final String[] ONE_LOAN =
            loan(0, "1001", "01", "2026-11-25", "AUTOMATED_UNPAIDS", "REPRESENTATION", "");

    private static void assertContainsAll(String body, String... expected) {
        for (String text : expected) {
            assertTrue(body.contains(text), () -> "page should contain '" + text + "' but was: " + body);
        }
    }

    @Test
    void theStrategyPageShowsEveryStrategyWithItsCommunicationsAndTheNotice() throws Exception {
        var response = get("/strategies");

        assertEquals(200, response.statusCode());
        assertContainsAll(response.body(), "MP_DIGI_REP", "MP_DIGI_TECD", "MP_NON_DIGI_REP", "MP_NON_DIGI_TECD",
                "scenario: REPRESENTATION", "customer-type: DIGITAL", "MP_DIGI_REP_01", "CBP-AR-E-MP", "OUTBOUND_DIAL", "TBC_");
        assertFalse(response.body().contains("<input"));
        assertFalse(response.body().contains("Export"));
    }

    @Test
    void theStrategiesCannotBeEditedOrExported() throws Exception {
        assertTrue(post("/strategies/edit").statusCode() >= 400);
        assertTrue(post("/strategies/0/communications/add").statusCode() >= 400);
        assertTrue(get("/strategies/export").statusCode() >= 400);
        assertTrue(get("/strategies/communications.yml").statusCode() >= 400);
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
    void theSimulationPageShowsTheSampleLoansAsEditableRowsAndLoadsHtmx() throws Exception {
        var response = get("/simulation");

        assertEquals(200, response.statusCode());
        assertContainsAll(response.body(), "loans[0].loanNumber", "value=\"1001\"", "loans[6].scenario", "loans[0].customerType",
                "AUTOMATED_UNPAIDS", "Add loan", "Remove", "htmx.min.js");
        assertEquals(200, get("/webjars/htmx.org/dist/htmx.min.js").statusCode());
    }

    @Test
    void runningTheSimulationReturnsOneRowPerLoanWithEachKindOfOutcome() throws Exception {
        var response = post("/simulation/run", join(
                loan(0, "1001", "01", "2026-12-01", "AUTOMATED_UNPAIDS", "REPRESENTATION", ""),
                loan(1, "1004", "01", "2026-11-20", "AUTOMATED_UNPAIDS", "REPRESENTATION", "PAID_OFF"),
                loan(2, "1005", "01", "2026-12-01", "MANUAL_UNPAIDS", "SOMETHING_NEW", ""),
                loan(3, "1001", "01", "2026-12-01", "MANUAL_UNPAIDS", "REPRESENTATION", "")));

        assertEquals(200, response.statusCode());
        assertContainsAll(response.body(), "Planned", "Skipped", "No strategy",
                "MP_DIGI_REP", "loan is paid off", "no strategy matches", "already planned for anchor date");
    }

    @Test
    void aLoanThatIsNotCompleteIsReportedInsteadOfRunning() throws Exception {
        var response = post("/simulation/run", loan(0, "1001", "01", "soon", "AUTOMATED_UNPAIDS", "", ""));

        assertEquals(200, response.statusCode());
        assertContainsAll(response.body(), "Row 1: anchor date must be a date such as 2026-12-01", "Row 1: scenario is required");
    }

    @Test
    void addingALoanKeepsWhatWasTypedAndAppendsABlankRow() throws Exception {
        var response = post("/simulation/loans/add", loan(0, "1001", "01", "2026-11-25", "AUTOMATED_UNPAIDS", "REPRESENTATION", ""));

        assertEquals(200, response.statusCode());
        assertContainsAll(response.body(), "value=\"1001\"", "loans[1].loanNumber");
    }

    @Test
    void removingALoanLeavesTheOthersRenumbered() throws Exception {
        var response = post("/simulation/loans/remove?index=0", join(
                loan(0, "1001", "01", "2026-11-25", "AUTOMATED_UNPAIDS", "REPRESENTATION", ""),
                loan(1, "1002", "01", "2026-12-01", "MANUAL_UNPAIDS", "TECHNICAL_DEFAULT", "")));

        assertEquals(200, response.statusCode());
        assertContainsAll(response.body(), "value=\"1002\"", "loans[0].loanNumber");
        assertFalse(response.body().contains("value=\"1001\""), () -> "1001 should be gone: " + response.body());
    }
}
