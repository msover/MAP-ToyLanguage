package interpreter.repository;

import interpreter.exceptions.InterpreterException;
import interpreter.model.ProgramState;
import interpreter.model.statement.NothingBurgerStatement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RepositoryTest {

    private ProgramState state;
    private IRepository repository;

    @BeforeEach
    void setUp() {
        state = ProgramState.of(new NothingBurgerStatement());
        repository = new Repository(state);
    }

    private static ProgramState newState() {
        return ProgramState.of(new NothingBurgerStatement());
    }

    @Test
    void newRepositoryHoldsOnlyTheMainProgram() {
        assertEquals(List.of(state), repository.getProgramStates());
        assertSame(state, repository.getProgramStates().getFirst());
    }

    @Test
    void getterReturnsANewListOnEveryCall() {
        assertNotSame(repository.getProgramStates(), repository.getProgramStates());
    }

    @Test
    void changingTheReturnedListDoesNotChangeTheRepository() {
        repository.getProgramStates().add(newState());
        repository.getProgramStates().clear();
        assertEquals(List.of(state), repository.getProgramStates());
    }

    @Test
    void setterReplacesTheProgramStatesInOrder() {
        ProgramState second = newState(), third = newState();
        repository.setProgramStates(List.of(third, state, second));
        assertEquals(List.of(third, state, second), repository.getProgramStates());
    }

    @Test
    void changingTheListAfterSettingItDoesNotChangeTheRepository() {
        List<ProgramState> states = new ArrayList<>(List.of(state, newState()));
        repository.setProgramStates(states);
        states.clear();
        assertEquals(2, repository.getProgramStates().size());
    }

    @Test
    void setterAcceptsAnImmutableListAndTheResultIsStillMutable() {
        repository.setProgramStates(List.of(state));
        List<ProgramState> states = repository.getProgramStates();
        assertDoesNotThrow(() -> states.add(newState()));
    }

    @Test
    void setterAcceptsAnEmptyList() {
        repository.setProgramStates(List.of());
        assertTrue(repository.getProgramStates().isEmpty());
    }

    @Test
    void storedStatesAreTheSameObjectsNotCopies() throws InterpreterException {
        repository.getProgramStates().getFirst().getExecutionStack().pop();
        assertFalse(state.isWorking());
    }

    @Test
    void logReturnsTheLogStringOfTheGivenState() {
        assertEquals(state.toLogString(), repository.logProgramStateExecution(state));
    }

    @Test
    void logWorksForAStateThatIsNotInTheRepository() {
        ProgramState other = newState();
        assertEquals(other.toLogString(), repository.logProgramStateExecution(other));
    }

    @Test
    void logFollowsChangesToTheState() throws InterpreterException {
        String before = repository.logProgramStateExecution(state);
        state.getExecutionStack().pop();
        String after = repository.logProgramStateExecution(state);
        assertNotEquals(before, after);
        assertEquals(state.toLogString(), after);
    }

    @Test
    void logStartsWithTheIdOfTheState() {
        assertTrue(repository.logProgramStateExecution(state).startsWith("Id <" + state.getId() + ">\n"));
    }
}
