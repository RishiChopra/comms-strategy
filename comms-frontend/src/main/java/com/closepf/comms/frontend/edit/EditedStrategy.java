package com.closepf.comms.frontend.edit;

import com.closepf.comms.frontend.view.Condition;
import com.closepf.comms.frontend.view.TimelineStep;
import java.util.List;

/**
 * One strategy after the typed values were checked. {@code problems} is empty when the values make a valid sequence, and
 * only then is there a {@code timeline}, so the page never draws a line it cannot stand behind.
 */
public record EditedStrategy(String name, List<Condition> conditions, List<StepRow> rows, List<String> problems,
                             List<TimelineStep> timeline) {

    public EditedStrategy {
        conditions = List.copyOf(conditions);
        rows = List.copyOf(rows);
        problems = List.copyOf(problems);
        timeline = List.copyOf(timeline);
    }
}
