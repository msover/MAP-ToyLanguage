package interpreter.controller;

import interpreter.exceptions.ExpressionException;
import interpreter.exceptions.InterpreterException;
import interpreter.exceptions.RepositoryException;
import interpreter.exceptions.StatementException;
import interpreter.model.ProgramState;
import interpreter.model.expression.IExpression;
import interpreter.model.expression.ReadHeapExpression;
import interpreter.model.expression.ValueExpression;
import interpreter.model.expression.VariableExpression;
import interpreter.model.statement.*;
import interpreter.model.type.ToyIntegerType;
import interpreter.model.type.ToyReferenceType;
import interpreter.model.value.ToyIntegerValue;
import interpreter.model.value.ToyReferenceValue;
import interpreter.repository.Repository;
import interpreter.view.Examples;
import interpreter.view.Listeners.LogFileListener;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ControllerTest {

    @TempDir
    Path dir;

    private List<String[]> trace;

    @BeforeEach
    void setUp() {
        trace = new ArrayList<>();
    }

    @Test
    void example1ProducesExpectedTrace() throws InterpreterException {
        runWithTrace(Examples.example1());
        // every step twice: before it and after it
        String[][] expected = {
                {"{int v; (v = 2; print(v))}", "{}", "{}"},
                {"{int v | v = 2; print(v)}", "{}", "{}"},
                {"{int v | v = 2; print(v)}", "{}", "{}"},
                {"{v = 2; print(v)}", "{v -> 0}", "{}"},
                {"{v = 2; print(v)}", "{v -> 0}", "{}"},
                {"{v = 2 | print(v)}", "{v -> 0}", "{}"},
                {"{v = 2 | print(v)}", "{v -> 0}", "{}"},
                {"{print(v)}", "{v -> 2}", "{}"},
                {"{print(v)}", "{v -> 2}", "{}"},
                {"{}", "{v -> 2}", "{2}"},
        };
        assertEquals(expected.length, trace.size());
        for (int step = 0; step < expected.length; step++) {
            assertArrayEquals(expected[step], trace.get(step), "step " + step);
        }
    }

    private ProgramState runWithTrace(IStatement program) throws InterpreterException {
        ProgramState state = ProgramState.of(program);
        Repository repository = newRepository(state);
        Controller controller = new Controller(repository);
        controller.addListener(new LogFileListener(repository, logFile().toString()));
        controller.addListener(new TraceListener());
        controller.runUninterrupted();
        return state;
    }

    private Repository newRepository(ProgramState state) {
        return new Repository(state);
    }

    private Path logFile() {
        return dir.resolve("log.txt");
    }

    @Test
    void example1PrintsTwo() throws InterpreterException {
        ProgramState state = run(Examples.example1());
        assertEquals("{2}", state.getSystemOut().toString());
        assertEquals("{v -> 2}", state.getSymbolTable().toString());
    }

    private ProgramState run(IStatement program) throws InterpreterException {
        ProgramState state = ProgramState.of(program);
        Repository repository = newRepository(state);
        Controller controller = new Controller(repository);
        controller.addListener(new LogFileListener(repository, logFile().toString()));
        controller.runUninterrupted();
        return state;
    }

    @Test
    void example2PrintsEighteen() throws InterpreterException {
        ProgramState state = run(Examples.example2());
        assertEquals(new ToyIntegerValue(18), state.getSystemOut().get(0));
        assertEquals("{a -> 17, b -> 18}", state.getSymbolTable().toString());
    }

    @Test
    void example3PrintsTwo() throws InterpreterException {
        ProgramState state = run(Examples.example3());
        assertEquals(new ToyIntegerValue(2), state.getSystemOut().get(0));
        assertEquals(new ToyIntegerValue(2), state.getSymbolTable().lookup("v"));
    }


    @Test
    void fileExampleReadsBothNumbersAndClosesTheFile() throws Exception {
        Path in = dir.resolve("test.in");
        Files.writeString(in, "15\n50\n");
        ProgramState state = run(Examples.fileExample(in.toString()));
        assertEquals(new ToyIntegerValue(15), state.getSystemOut().get(0));
        assertEquals(new ToyIntegerValue(50), state.getSystemOut().get(1));
        assertEquals(2, state.getSystemOut().size());
        assertTrue(state.getFileTable().toMap().isEmpty());
    }

    @Test
    void fileExampleOnAnEmptyFilePrintsZeroTwice() throws Exception {
        Path in = dir.resolve("empty.in");
        Files.writeString(in, "");
        ProgramState state = run(Examples.fileExample(in.toString()));
        assertEquals(new ToyIntegerValue(0), state.getSystemOut().get(0));
        assertEquals(new ToyIntegerValue(0), state.getSystemOut().get(1));
        assertTrue(state.getFileTable().toMap().isEmpty());
    }

    @Test
    void fileExampleOnAMissingFileThrows() {
        String missing = dir.resolve("missing.in").toString();
        assertThrows(StatementException.class, () -> run(Examples.fileExample(missing)));
    }

    @Test
    void fileExampleOnANonNumberFileThrows() throws Exception {
        Path in = dir.resolve("bad.in");
        Files.writeString(in, "abc\n");
        assertThrows(StatementException.class, () -> run(Examples.fileExample(in.toString())));
    }

    @Test
    void fileExampleLogShowsTheOpenFile() throws Exception {
        Path in = dir.resolve("test.in");
        Files.writeString(in, "15\n50\n");
        run(Examples.fileExample(in.toString()));
        String log = Files.readString(logFile());
        assertTrue(log.contains("FileTable:\n" + in + "\n"));
    }

    @Test
    void example5PrintsFive() throws InterpreterException {
        ProgramState state = run(Examples.example5());
        assertEquals(1, state.getSystemOut().size());
        assertEquals(new ToyIntegerValue(5), state.getSystemOut().get(0));
    }

    @Test
    void heapProgramLogShowsTheHeap() throws Exception {
        run(sequence(
                new ObjectDeclarationStatement("v", refInt()),
                new NewStatement("v", number(20))));
        String log = Files.readString(logFile());
        String lastEntry = log.substring(log.lastIndexOf("ExeStack:"));
        assertTrue(lastEntry.contains("SymTable:\nv --> (1, int)\n"));
        assertTrue(lastEntry.contains("Heap:\n1 --> 20\n"));
    }

    private static IStatement sequence(IStatement... statements) {
        IStatement result = statements[statements.length - 1];
        for (int i = statements.length - 2; i >= 0; i--) result = new CompoundStatement(statements[i], result);
        return result;
    }

    private static ToyReferenceType refInt() {
        return new ToyReferenceType(new ToyIntegerType());
    }

    private static IExpression number(int n) {
        return new ValueExpression(new ToyIntegerValue(n));
    }

    @Test
    void ex9LogShowsTheHeapAfterTheLastNew() throws Exception {
        run(Examples.example9());
        assertTrue(Files.readString(logFile()).contains("Heap:\n1 --> 20\n2 --> (1, int)\n3 --> 30\n"));
    }

    @Test
    void garbageCollectorRemovesAnUnreachableLocation() throws InterpreterException {
        ProgramState state = run(overwrittenReference());
        assertEquals(Map.of(2, new ToyIntegerValue(30)), state.getHeap().getContent());
    }

    /**
     * Ref int v; new(v, 20); new(v, 30); nop  ->  location 1 becomes garbage
     * (the collector runs at the start of a round, so the nop gives it one more round)
     */
    private static IStatement overwrittenReference() {
        return sequence(
                new ObjectDeclarationStatement("v", refInt()),
                new NewStatement("v", number(20)),
                new NewStatement("v", number(30)),
                new NothingBurgerStatement());
    }

    @Test
    void garbageMadeByTheLastStepIsNotCollected() throws InterpreterException {
        ProgramState state = run(sequence(
                new ObjectDeclarationStatement("v", refInt()),
                new NewStatement("v", number(20)),
                new NewStatement("v", number(30))));
        assertEquals(Map.of(1, new ToyIntegerValue(20), 2, new ToyIntegerValue(30)), state.getHeap().getContent());
    }

    @Test
    void garbageCollectorDoesNotReuseTheFreedAddress() throws InterpreterException {
        ProgramState state = run(sequence(
                new ObjectDeclarationStatement("v", refInt()),
                new NewStatement("v", number(20)),
                new NewStatement("v", number(30)),
                new NewStatement("v", number(40)),
                new NothingBurgerStatement()));
        assertEquals(Map.of(3, new ToyIntegerValue(40)), state.getHeap().getContent());
    }

    @Test
    void logShowsTheHeapBeforeAndAfterTheCollection() throws Exception {
        run(overwrittenReference());
        String[] entries = Files.readString(logFile()).split("ExeStack:");
        int before = -1;
        for (int i = 0; i < entries.length; i++) {
            if (entries[i].contains("Heap:\n1 --> 20\n2 --> 30\n")) {
                before = i;
                break;
            }
        }
        assertTrue(before > 0, "the log must show both locations right after new(v, 30)");
        assertTrue(entries[before + 1].contains("Heap:\n2 --> 30\n"));
        assertFalse(entries[before + 1].contains("1 --> 20"), "the next entry is after the collection");
    }

    @Test
    void garbageCollectorKeepsEverythingThatIsStillInUse() throws InterpreterException {
        // Ex7: nothing becomes garbage
        ProgramState state = run(sequence(
                new ObjectDeclarationStatement("v", refInt()),
                new NewStatement("v", number(20)),
                new ObjectDeclarationStatement("a", new ToyReferenceType(refInt())),
                new NewStatement("a", variable("v"))));
        assertEquals(2, state.getHeap().size());
    }

    private static IExpression variable(String name) {
        return new VariableExpression(name);
    }

    @Test
    void readingANullReferenceStopsTheProgram() {
        // Ref int v; print(rH(v))
        IStatement program = sequence(
                new ObjectDeclarationStatement("v", refInt()),
                new PrintStatement(readHeap(variable("v"))));
        assertThrows(ExpressionException.class, () -> run(program));
    }

    private static IExpression readHeap(IExpression e) {
        return new ReadHeapExpression(e);
    }

    @Test
    void example6PrintsTheTwoReferences() throws InterpreterException {
        ProgramState state = run(Examples.example6());
        assertEquals("{(1, int), (2, Ref(int))}", state.getSystemOut().toString());
        assertEquals("{1 -> 20, 2 -> (1, int)}", state.getHeap().toString());
        assertEquals(new ToyReferenceValue(1, new ToyIntegerType()), state.getSymbolTable().lookup("v"));
        assertEquals(new ToyReferenceValue(2, refInt()), state.getSymbolTable().lookup("a"));
    }

    @Test
    void example7PrintsTwentyAndTwentyFive() throws InterpreterException {
        ProgramState state = run(Examples.example7());
        assertEquals("{20, 25}", state.getSystemOut().toString());
        assertEquals("{1 -> 20, 2 -> (1, int)}", state.getHeap().toString());
        assertEquals(new ToyReferenceValue(1, new ToyIntegerType()), state.getSymbolTable().lookup("v"));
        assertEquals(new ToyReferenceValue(2, refInt()), state.getSymbolTable().lookup("a"));
    }

    @Test
    void example8PrintsTwentyAndThirtyFive() throws InterpreterException {
        ProgramState state = run(Examples.example8());
        assertEquals("{20, 35}", state.getSystemOut().toString());
        assertEquals(Map.of(1, new ToyIntegerValue(30)), state.getHeap().getContent());
        assertEquals(new ToyReferenceValue(1, new ToyIntegerType()), state.getSymbolTable().lookup("v"));
    }

    @Test
    void example9PrintsTwenty() throws InterpreterException {
        ProgramState state = run(Examples.example9());
        assertEquals("{20}", state.getSystemOut().toString());
        assertEquals("{1 -> 20, 2 -> (1, int), 3 -> 30}", state.getHeap().toString());
    }

    @Test
    void example10PrintsFourDownToZero() throws InterpreterException {
        ProgramState state = run(Examples.example10());
        assertEquals("{4, 3, 2, 1, 0}", state.getSystemOut().toString());
        assertEquals(new ToyIntegerValue(0), state.getSymbolTable().lookup("v"));
        assertTrue(state.getHeap().isEmpty());
    }

    @Test
    void heapExamplesLogTheHeapInEveryEntry() throws Exception {
        run(Examples.example9());
        String log = Files.readString(logFile());
        assertEquals(countOccurrences(log, "ExeStack:"), countOccurrences(log, "Heap:"));
    }

    private static int countOccurrences(String text, String part) {
        int count = 0;
        for (int i = text.indexOf(part); i >= 0; i = text.indexOf(part, i + 1)) count++;
        return count;
    }

    @Test
    void completeExecutionEmptiesTheStack() throws InterpreterException {
        assertTrue(run(Examples.example2()).getExecutionStack().isEmpty());
    }

    private static IStatement printNumber(int n) {
        return new PrintStatement(new ValueExpression(new ToyIntegerValue(n)));
    }

    @Test
    void errorStopsExecutionAndReachesTheCaller() {
        IStatement program = new CompoundStatement(printNumber(1),
                new AssignmentStatement("x", new ValueExpression(new ToyIntegerValue(1))));
        assertThrows(StatementException.class, () -> runWithTrace(program));
        assertEquals(5, trace.size());
        assertEquals("{1}", trace.get(4)[2]);
    }

    @Test
    void listenerIsCalledTwicePerStep() throws InterpreterException {
        // 3 steps: the compound statement, print(1), print(2)  ->  2 * 3
        runWithTrace(new CompoundStatement(printNumber(1), printNumber(2)));
        assertEquals(6, trace.size());
    }

    @Test
    void runningWithoutListenersWorks() throws InterpreterException {
        ProgramState state = ProgramState.of(Examples.example1());
        new Controller(newRepository(state)).runUninterrupted();
        assertEquals(new ToyIntegerValue(2), state.getSystemOut().get(0));
        assertFalse(Files.exists(logFile()));
    }

    @Test
    void listenersAreCalledInTheOrderGiven() throws InterpreterException {
        List<String> calls = new ArrayList<>();
        ProgramState state = ProgramState.of(printNumber(1));
        Controller controller = new Controller(newRepository(state));
        controller.addListener(new NamedListener("first", calls));
        controller.addListener(new NamedListener("second", calls));
        controller.runUninterrupted();
        assertEquals(List.of("first", "second", "first", "second"), calls);
    }

    @Test
    void failingListenerStopsExecution() {
        ProgramState state = ProgramState.of(new CompoundStatement(printNumber(1), printNumber(2)));
        Controller controller = new Controller(newRepository(state));
        controller.addListener(new FailingListener());
        assertThrows(RepositoryException.class, () -> controller.runUninterrupted());
        assertTrue(state.getSystemOut().isEmpty());
    }

    @Test
    void logFileContainsTheFiveSectionsInOrder() throws Exception {
        run(Examples.example1());
        String log = Files.readString(logFile());
        int a = log.indexOf("ExeStack:"), b = log.indexOf("SymTable:"),
                c = log.indexOf("Out:"), d = log.indexOf("FileTable:"), e = log.indexOf("Heap:");
        assertTrue(0 <= a && a < b && b < c && c < d && d < e);
    }

    @Test
    void logFileHasTwoEntriesPerStep() throws Exception {
        run(new CompoundStatement(printNumber(1), printNumber(2)));
        assertEquals(6, countOccurrences(Files.readString(logFile()), "ExeStack:"));
    }

    @Test
    void logFileEndsWithTheFinalState() throws Exception {
        run(Examples.example1());
        String log = Files.readString(logFile());
        String lastEntry = log.substring(log.lastIndexOf("ExeStack:"));
        assertEquals("ExeStack:\nSymTable:\nv --> 2\nOut:\n2\nFileTable:\nHeap:\n", lastEntry.strip() + "\n");
    }

    @Test
    void logFileKeepsTheStatesBeforeAnError() throws Exception {
        IStatement program = new CompoundStatement(printNumber(1),
                new AssignmentStatement("x", new ValueExpression(new ToyIntegerValue(1))));
        assertThrows(StatementException.class, () -> run(program));
        assertEquals(5, countOccurrences(Files.readString(logFile()), "ExeStack:"));
    }

    @Test
    void runningTwiceAppendsToTheLog() throws Exception {
        run(printNumber(1));
        run(printNumber(1));
        assertEquals(4, countOccurrences(Files.readString(logFile()), "ExeStack:"));
    }

    @Test
    void unwritableLogFileThrowsRepositoryException() throws IOException {
        Path folder = Files.createDirectory(dir.resolve("folder"));
        ProgramState state = ProgramState.of(printNumber(1));
        Repository repository = new Repository(state);
        Controller controller = new Controller(repository);
        controller.addListener(new LogFileListener(repository, folder.toString()));
        assertThrows(RepositoryException.class, () -> controller.runUninterrupted());
    }

    private static class NamedListener implements ProgramStateListener {
        private final String name;
        private final List<String> calls;

        NamedListener(String name, List<String> calls) {
            this.name = name;
            this.calls = calls;
        }

        @Override
        public void onStateChanged(ProgramState s) {
            calls.add(name);
        }
    }

    private static class FailingListener implements ProgramStateListener {
        @Override
        public void onStateChanged(ProgramState s) throws InterpreterException {
            throw new RepositoryException("listener failed");
        }
    }

    private class TraceListener implements ProgramStateListener {
        @Override
        public void onStateChanged(ProgramState s) {
            trace.add(new String[]{
                    s.getExecutionStack().toString(),
                    s.getSymbolTable().toString(),
                    s.getSystemOut().toString()});
        }
    }

    // ---- A5: several threads ----

    private static IStatement fork(IStatement... body) {
        return new ForkStatement(sequence(body));
    }

    /**
     * Ex11: int v; Ref int a; v = 10; new(a, 22);
     * fork(wH(a, 30); v = 32; print(v); print(rH(a))); print(v); print(rH(a))
     */
    private static IStatement example11() {
        return sequence(
                new ObjectDeclarationStatement("v", new ToyIntegerType()),
                new ObjectDeclarationStatement("a", refInt()),
                new AssignmentStatement("v", number(10)),
                new NewStatement("a", number(22)),
                fork(new WriteHeapStatement("a", number(30)),
                        new AssignmentStatement("v", number(32)),
                        new PrintStatement(variable("v")),
                        new PrintStatement(readHeap(variable("a")))),
                new PrintStatement(variable("v")),
                new PrintStatement(readHeap(variable("a"))));
    }

    /** Runs the program and returns every program state the listeners saw, the main one first. */
    private List<ProgramState> runAndCollectStates(IStatement program) throws InterpreterException {
        Set<ProgramState> seen = new LinkedHashSet<>();
        ProgramState state = ProgramState.of(program);
        Repository repository = newRepository(state);
        Controller controller = new Controller(repository);
        controller.addListener(new LogFileListener(repository, logFile().toString()));
        controller.addListener(seen::add);
        controller.runUninterrupted();
        return List.copyOf(seen);
    }

    private static List<String> sortedOut(ProgramState state) {
        return state.getSystemOut().toList().stream().map(Object::toString).sorted().toList();
    }

    @Test
    void removeCompletedProgramsKeepsOnlyTheWorkingStatesInOrder() throws InterpreterException {
        ProgramState first = ProgramState.of(printNumber(1));
        ProgramState done = ProgramState.of(printNumber(2));
        done.getExecutionStack().pop();
        ProgramState last = ProgramState.of(printNumber(3));
        Controller controller = new Controller(newRepository(first));
        assertEquals(List.of(first, last), controller.removeCompletedPrograms(List.of(first, done, last)));
    }

    @Test
    void removeCompletedProgramsReturnsAMutableList() {
        ProgramState state = ProgramState.of(printNumber(1));
        List<ProgramState> result = new Controller(newRepository(state)).removeCompletedPrograms(List.of(state));
        assertDoesNotThrow(() -> result.add(ProgramState.of(printNumber(2))));
    }

    @Test
    void removeCompletedProgramsOfOnlyFinishedStatesIsEmpty() throws InterpreterException {
        ProgramState done = ProgramState.of(printNumber(1));
        done.getExecutionStack().pop();
        assertTrue(new Controller(newRepository(done)).removeCompletedPrograms(List.of(done)).isEmpty());
    }

    @Test
    void forkedThreadStartsRunningInTheNextRound() throws InterpreterException {
        List<Integer> ids = new ArrayList<>();
        List<String> stacks = new ArrayList<>();
        ProgramState main = ProgramState.of(fork(printNumber(1)));
        Controller controller = new Controller(newRepository(main));
        controller.addListener(s -> {
            ids.add(s.getId());
            stacks.add(s.getExecutionStack().toString());
        });
        controller.runUninterrupted();
        // round 1: main before, main after, child after (not run yet); round 2: only the child
        assertEquals(5, ids.size());
        int child = ids.get(2);
        assertNotEquals(main.getId(), child);
        assertEquals(List.of(main.getId(), main.getId(), child, child, child), ids);
        assertEquals("{print(1)}", stacks.get(2));
        assertEquals("{}", stacks.get(4));
        assertEquals("{1}", main.getSystemOut().toString());
    }

    @Test
    void repositoryHoldsBothThreadsAfterTheRoundWithTheFork() throws InterpreterException {
        ProgramState main = ProgramState.of(fork(printNumber(1)));
        Repository repository = newRepository(main);
        Controller controller = new Controller(repository);
        List<Integer> sizes = new ArrayList<>();
        controller.addListener(s -> sizes.add(repository.getProgramStates().size()));
        controller.runUninterrupted();
        // the listeners of round 2 run after round 1 saved [main, child]
        assertEquals(2, sizes.get(3));
    }

    @Test
    void example11GivesTheResultOfTheLab() throws InterpreterException {
        List<ProgramState> states = runAndCollectStates(example11());
        assertEquals(2, states.size());
        ProgramState main = states.get(0), child = states.get(1);
        assertEquals(new ToyIntegerValue(10), main.getSymbolTable().lookup("v"));
        assertEquals(new ToyReferenceValue(1, new ToyIntegerType()), main.getSymbolTable().lookup("a"));
        assertEquals(new ToyIntegerValue(32), child.getSymbolTable().lookup("v"));
        assertEquals(new ToyReferenceValue(1, new ToyIntegerType()), child.getSymbolTable().lookup("a"));
        assertEquals(Map.of(1, new ToyIntegerValue(30)), main.getHeap().getContent());
        // two threads may print in the same round, so the order of Out is not fixed
        assertEquals(List.of("10", "30", "30", "32"), sortedOut(main));
        assertSame(main.getSystemOut(), child.getSystemOut());
    }

    @Test
    void example11LogShowsBothThreads() throws Exception {
        List<ProgramState> states = runAndCollectStates(example11());
        String log = Files.readString(logFile());
        assertTrue(log.contains("Id <" + states.get(0).getId() + ">\n"));
        assertTrue(log.contains("Id <" + states.get(1).getId() + ">\n"));
    }

    @Test
    void everyForkCreatesANewThread() throws InterpreterException {
        List<ProgramState> states = runAndCollectStates(sequence(
                fork(printNumber(1)),
                fork(printNumber(2), fork(printNumber(3))),
                printNumber(4)));
        assertEquals(4, states.size());
        assertEquals(4, states.stream().map(ProgramState::getId).distinct().count());
        assertEquals(List.of("1", "2", "3", "4"), sortedOut(states.getFirst()));
    }

    @Test
    void errorInAForkedThreadReachesTheCallerAsItself() {
        // x is not declared
        IStatement program = sequence(fork(new AssignmentStatement("x", number(1))), printNumber(1), printNumber(2));
        assertThrows(StatementException.class, () -> run(program));
    }

    @Test
    void expressionErrorInAForkedThreadKeepsItsType() {
        IStatement program = sequence(
                new ObjectDeclarationStatement("v", refInt()),
                fork(new PrintStatement(readHeap(variable("v")))),
                printNumber(1));
        assertThrows(ExpressionException.class, () -> run(program));
    }

    @Test
    void garbageCollectorKeepsALocationReachableOnlyFromAChildThread() throws InterpreterException {
        // Ref int a; fork(new(a, 5); nop; print(rH(a))); nop; nop; nop
        // the main thread's a stays null, only the child's a points to location 1
        List<ProgramState> states = runAndCollectStates(sequence(
                new ObjectDeclarationStatement("a", refInt()),
                fork(new NewStatement("a", number(5)), new NothingBurgerStatement(),
                        new PrintStatement(readHeap(variable("a")))),
                new NothingBurgerStatement(), new NothingBurgerStatement(), new NothingBurgerStatement()));
        assertEquals("{5}", states.getFirst().getSystemOut().toString());
        assertEquals(Map.of(1, new ToyIntegerValue(5)), states.getFirst().getHeap().getContent());
    }

    @Test
    void garbageCollectorStillRemovesGarbageMadeByAChildThread() throws InterpreterException {
        // Ref int a; fork(new(a, 5); new(a, 6); nop)  ->  location 1 becomes garbage in the child
        List<ProgramState> states = runAndCollectStates(sequence(
                new ObjectDeclarationStatement("a", refInt()),
                fork(new NewStatement("a", number(5)), new NewStatement("a", number(6)), new NothingBurgerStatement())));
        assertEquals(Map.of(2, new ToyIntegerValue(6)), states.getFirst().getHeap().getContent());
    }
}
