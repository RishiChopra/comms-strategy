package com.closepf.comms.frontend.edit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.closepf.comms.strategy.Channel;
import com.closepf.comms.strategy.Communication;
import com.closepf.comms.strategy.Criteria;
import com.closepf.comms.strategy.Sequence;
import com.closepf.comms.strategy.Strategy;
import com.closepf.comms.strategy.StrategyBook;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class StrategyDraftTest {

    private static final StrategyBook BOOK = new StrategyBook(List.of(new Strategy("s",
            new Criteria(Map.of("context", "PL", "scenario", "REPRESENTATION")),
            new Sequence(List.of(new Communication("A", Channel.LETTER, 3, "T"))))));

    private static final StrategyEdits LATER = new StrategyEdits(List.of(new StrategyEdit(List.of(new StepEdit("A", "LETTER", "9", "T")))));

    private final StrategyDraft draft = new StrategyDraft();

    @Test
    void aNewDraftIsTheConfiguration() {
        assertEquals(StrategyEditor.apply(BOOK, StrategyEdits.none()), draft.current(BOOK));
    }

    @Test
    void whatWasTypedIsKeptUntilReset() {
        draft.replace(LATER);

        assertEquals(StrategyEditor.apply(BOOK, LATER), draft.current(BOOK));
        assertEquals(true, draft.current(BOOK).changed());

        draft.reset();

        assertEquals(StrategyEditor.apply(BOOK, StrategyEdits.none()), draft.current(BOOK));
    }

    @Test
    void anAddedCommunicationIsKeptUntilReset() {
        draft.addCommunication(BOOK, StrategyEdits.none(), 0);

        assertEquals(List.of(new StepRow("A", "LETTER", "3", "T"), new StepRow("A-2", "LETTER", "10", "T-2")),
                draft.current(BOOK).strategies().getFirst().rows());

        draft.reset();

        assertEquals(List.of(new StepRow("A", "LETTER", "3", "T")), draft.current(BOOK).strategies().getFirst().rows());
    }

    @Test
    void aRemovedCommunicationIsKeptUntilReset() {
        var typed = new StrategyEdits(List.of(new StrategyEdit(List.of(
                new StepEdit("A", "LETTER", "3", "T"), new StepEdit("A-2", "LETTER", "10", "T-2")))));

        draft.removeCommunication(BOOK, typed, 0, 0);

        assertEquals(List.of(new StepRow("A-2", "LETTER", "10", "T-2")), draft.current(BOOK).strategies().getFirst().rows());

        draft.reset();

        assertEquals(List.of(new StepRow("A", "LETTER", "3", "T")), draft.current(BOOK).strategies().getFirst().rows());
    }
}
