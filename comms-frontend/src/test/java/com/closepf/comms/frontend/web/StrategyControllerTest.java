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
                p + "origin=" + origin, p + "context=PL", p + "scenario=" + scenario, p + "loanStatus=" + status};
    }

    private static String[] join(String[]... parts) {
        return java.util.Arrays.stream(parts).flatMap(java.util.Arrays::stream).toArray(String[]::new);
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + environment.getProperty("local.server.port") + path);
    }

    /** One client for the whole test, with cookies, so the edited strategies stay with the "browser session". */
    private final HttpClient client = HttpClient.newBuilder().cookieHandler(new java.net.CookieManager()).build();

    private HttpResponse<String> send(HttpRequest request) throws Exception {
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    /** The fields of one communication on the strategies page: strategy and step positions start at 0. */
    private static String[] step(int strategy, int step, String code, String channel, String day, String template) {
        String p = "strategies%5B" + strategy + "%5D.steps%5B" + step + "%5D.";
        return new String[] {p + "code=" + code, p + "channel=" + channel, p + "day=" + day, p + "template=" + template};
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
        assertContainsAll(response.body(), "pl-representation", "pl-technical-default", "pl-no-dd-mandate",
                "scenario: REPRESENTATION", "REP-1", "PL_REP_2", "LETTER", "placeholders",
                "strategies[0].steps[0].day", "strategies[2].steps[1].template");
        assertFalse(response.body().contains("Reset to configuration"));
    }

    @Test
    void aValidEditIsKeptAndOffersAReset() throws Exception {
        var response = post("/strategies/edit", join(step(0, 0, "REP-1", "LETTER", "5", "PL_REP_1"), step(0, 1, "REP-2", "EMAIL", "20", "PL_REP_2")));

        assertEquals(200, response.statusCode());
        assertContainsAll(response.body(), "You have edited the strategies", "Reset to configuration", "value=\"20\"");
        assertFalse(response.body().contains("must come on a later day"));
    }

    @Test
    void anInvalidEditShowsTheCoreMessageAndNoTimelineForThatStrategy() throws Exception {
        var response = post("/strategies/edit", join(step(0, 0, "REP-1", "LETTER", "10", "PL_REP_1"), step(0, 1, "REP-2", "LETTER", "10", "PL_REP_2")));

        assertEquals(200, response.statusCode());
        assertContainsAll(response.body(), "Communication REP-2 must come on a later day than REP-1", "value=\"10\"");
    }

    @Test
    void theSimulationUsesTheEditedStrategiesAndSaysSo() throws Exception {
        post("/strategies/edit", join(step(0, 0, "REP-1", "LETTER", "5", "PL_REP_1"), step(0, 1, "REP-2", "LETTER", "20", "PL_REP_2")));

        assertContainsAll(get("/simulation").body(), "Using the strategies you edited");
        assertContainsAll(post("/simulation/run", ONE_LOAN).body(), "Planned", "pl-representation");
    }

    @Test
    void aSimulationWithInvalidStrategiesIsRefusedWithTheirProblems() throws Exception {
        post("/strategies/edit", join(step(0, 0, "REP-1", "LETTER", "10", "PL_REP_1"), step(0, 1, "REP-2", "LETTER", "10", "PL_REP_2")));

        var response = post("/simulation/run", ONE_LOAN);

        assertContainsAll(response.body(), "The simulation did not run",
                "pl-representation: Communication REP-2 must come on a later day than REP-1");
    }

    @Test
    void thePlusButtonAddsTheNextCommunicationAndKeepsWhatWasTyped() throws Exception {
        var response = post("/strategies/0/communications/add", join(step(0, 0, "REP-1", "LETTER", "4", "PL_REP_1"), step(0, 1, "REP-2", "EMAIL", "12", "PL_REP_2")));

        assertEquals(200, response.statusCode());
        assertContainsAll(response.body(), "strategies[0].steps[2].day", "REP-3", "value=\"PL_REP_3\"", "value=\"19\"",
                "value=\"12\"", "You have edited the strategies");
    }

    @Test
    void anAddedCommunicationIsPlannedByTheSimulation() throws Exception {
        post("/strategies/0/communications/add");

        var response = post("/simulation/run", ONE_LOAN);

        assertContainsAll(response.body(), "Planned", "REP-3");
    }

    @Test
    void theMinusButtonRemovesThatCommunicationAndKeepsWhatWasTypedInTheRest() throws Exception {
        var response = post("/strategies/0/communications/0/remove", join(step(0, 0, "REP-1", "LETTER", "4", "PL_REP_1"), step(0, 1, "REP-2", "EMAIL", "12", "PL_REP_2")));

        assertEquals(200, response.statusCode());
        assertContainsAll(response.body(), "REP-2", "value=\"12\"", "value=\"EMAIL\"", "You have edited the strategies");
        assertFalse(response.body().contains("strategies[0].steps[1].day"));
        assertFalse(response.body().contains("value=\"PL_REP_1\""));
    }

    @Test
    void aRemovedCommunicationIsNotPlannedByTheSimulation() throws Exception {
        post("/strategies/0/communications/1/remove");

        var response = post("/simulation/run", ONE_LOAN);

        assertContainsAll(response.body(), "Planned", "REP-1");
        assertFalse(response.body().contains("REP-2"));
    }

    @Test
    void theLastCommunicationOfAStrategyCannotBeRemoved() throws Exception {
        var response = post("/strategies/0/communications/0/remove", step(0, 0, "REP-1", "LETTER", "3", "PL_REP_1"));

        assertEquals(200, response.statusCode());
        assertContainsAll(response.body(), "strategies[0].steps[0].day", "REP-1");
    }

    @Test
    void theExportShowsTheConfiguredStrategiesAsYamlWithCopyAndDownload() throws Exception {
        var response = get("/strategies/export");

        assertEquals(200, response.statusCode());
        assertContainsAll(response.body(), "id=\"export-yaml\"", "communication:", "- name: pl-representation",
                "{ code: REP-1, channel: LETTER, day: 3, template: PL_REP_1 }", "Copy", "Download communications.yml");
    }

    @Test
    void theExportCarriesTheEditsAndLeavesOutARemovedCommunication() throws Exception {
        post("/strategies/edit", join(step(0, 0, "REP-1", "EMAIL", "5", "PL_REP_1")));

        var response = get("/strategies/export");

        assertContainsAll(response.body(), "{ code: REP-1, channel: EMAIL, day: 5, template: PL_REP_1 }");
        assertFalse(response.body().contains("REP-2"));
    }

    @Test
    void anInvalidDraftHasNothingToExportAndSaysWhy() throws Exception {
        post("/strategies/edit", join(step(0, 0, "REP-1", "LETTER", "10", "PL_REP_1"), step(0, 1, "REP-2", "LETTER", "10", "PL_REP_2")));

        var response = get("/strategies/export");

        assertContainsAll(response.body(), "There is nothing to export",
                "pl-representation: Communication REP-2 must come on a later day than REP-1");
        assertFalse(response.body().contains("export-yaml"));
    }

    @Test
    void theDownloadIsAnAttachmentCalledCommunicationsYml() throws Exception {
        post("/strategies/edit", join(step(0, 0, "REP-1", "LETTER", "4", "PL_REP_1"), step(0, 1, "REP-2", "LETTER", "11", "PL_REP_2")));

        var response = get("/strategies/communications.yml");

        assertEquals(200, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Disposition").orElse("").contains("communications.yml"));
        assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith("application/yaml"));
        assertContainsAll(response.body(), "{ code: REP-1, channel: LETTER, day: 4, template: PL_REP_1 }");
    }

    @Test
    void theDownloadIsRefusedWhileTheStrategiesAreInvalid() throws Exception {
        post("/strategies/edit", join(step(0, 0, "REP-1", "LETTER", "10", "PL_REP_1"), step(0, 1, "REP-2", "LETTER", "10", "PL_REP_2")));

        var response = get("/strategies/communications.yml");

        assertEquals(409, response.statusCode());
        assertContainsAll(response.body(), "pl-representation: Communication REP-2 must come on a later day than REP-1");
    }

    @Test
    void thePageOffersTheExportButton() throws Exception {
        assertContainsAll(get("/strategies").body(), "Export YAML", "id=\"export\"");
    }

    @Test
    void resetGoesBackToTheConfiguration() throws Exception {
        post("/strategies/edit", join(step(0, 0, "REP-1", "LETTER", "5", "PL_REP_1"), step(0, 1, "REP-2", "LETTER", "20", "PL_REP_2")));

        var response = post("/strategies/reset");

        assertFalse(response.body().contains("You have edited the strategies"));
        assertFalse(get("/simulation").body().contains("Using the strategies you edited"));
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
        assertContainsAll(response.body(), "loans[0].loanNumber", "value=\"1001\"", "loans[5].scenario",
                "AUTOMATED_UNPAIDS", "Add loan", "Remove", "htmx.min.js");
        assertEquals(200, get("/webjars/htmx.org/dist/htmx.min.js").statusCode());
    }

    @Test
    void runningTheSimulationReturnsOneRowPerLoanWithEachKindOfOutcome() throws Exception {
        var response = post("/simulation/run", join(
                loan(0, "1001", "01", "2026-11-25", "AUTOMATED_UNPAIDS", "REPRESENTATION", ""),
                loan(1, "1004", "01", "2026-11-20", "AUTOMATED_UNPAIDS", "REPRESENTATION", "PAID_OFF"),
                loan(2, "1005", "01", "2026-12-01", "MANUAL_UNPAIDS", "SOMETHING_NEW", ""),
                loan(3, "1001", "01", "2026-11-25", "MANUAL_UNPAIDS", "REPRESENTATION", "")));

        assertEquals(200, response.statusCode());
        assertContainsAll(response.body(), "Planned", "Skipped", "No strategy",
                "pl-representation", "loan is paid off", "no strategy matches", "already planned for anchor date");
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
