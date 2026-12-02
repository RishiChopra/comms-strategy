package com.closepf.comms.frontend.web;

import com.closepf.comms.config.StrategyYaml;
import com.closepf.comms.frontend.edit.EditedStrategies;
import com.closepf.comms.frontend.edit.StrategyDraft;
import com.closepf.comms.strategy.StrategyBook;
import java.nio.charset.StandardCharsets;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Turns the strategies as edited into the configuration file the jobs read, so a business change becomes a reviewed
 * and committed file. Nothing is written anywhere: the presenter copies or downloads it.
 */
@Controller
class StrategyExportController {

    static final String FILE_NAME = "communications.yml";

    private final StrategyBook book;
    private final StrategyDraft draft;

    StrategyExportController(StrategyBook book, StrategyDraft draft) {
        this.book = book;
        this.draft = draft;
    }

    /** The panel under the Export button: the YAML, or why there is none yet. */
    @GetMapping("/strategies/export")
    String panel(Model model) {
        EditedStrategies current = draft.current(book);
        model.addAttribute("problems", current.problems());
        current.book().ifPresent(valid -> model.addAttribute("yaml", StrategyYaml.of(valid)));
        return "strategies :: export";
    }

    @GetMapping("/strategies/" + FILE_NAME)
    ResponseEntity<String> download() {
        EditedStrategies current = draft.current(book);
        if (current.book().isEmpty()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).contentType(MediaType.TEXT_PLAIN)
                    .body(String.join("\n", current.problems()));
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(FILE_NAME).build().toString())
                .contentType(new MediaType("application", "yaml", StandardCharsets.UTF_8))
                .body(StrategyYaml.of(current.book().get()));
    }
}
