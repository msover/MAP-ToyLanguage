package interpreter.model.statement;

import interpreter.exceptions.InterpreterException;
import interpreter.model.ProgramState;
import interpreter.model.expression.IExpression;
import interpreter.model.expression.ValueExpression;
import interpreter.model.type.ToyIntegerType;
import interpreter.model.type.ToyReferenceType;
import interpreter.model.value.ToyIntegerValue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ForkStatementTest {

    private ProgramState parent;

    @BeforeEach
    void setUp() throws InterpreterException {
        parent = ProgramState.of(new NothingBurgerStatement());
        parent.getExecutionStack().pop();
        new ObjectDeclarationStatement("v", new ToyIntegerType()).execute(parent); // int v
    }

    private static IExpression num(int n) {
        return new ValueExpression(new ToyIntegerValue(n));
    }

    private ProgramState fork(IStatement body) throws InterpreterException {
        return new ForkStatement(body).execute(parent).orElseThrow();
    }

    @Test
    void forkReturnsANewProgramState() throws InterpreterException {
        Optional<ProgramState> child = new ForkStatement(new NothingBurgerStatement()).execute(parent);
        assertTrue(child.isPresent());
        assertNotSame(parent, child.get());
    }

    @Test
    void childGetsANewId() throws InterpreterException {
        assertNotEquals(parent.getId(), fork(new NothingBurgerStatement()).getId());
    }

    @Test
    void heapOutAndFileTableAreShared() throws InterpreterException {
        ProgramState child = fork(new NothingBurgerStatement());
        assertSame(parent.getHeap(), child.getHeap());
        assertSame(parent.getSystemOut(), child.getSystemOut());
        assertSame(parent.getFileTable(), child.getFileTable());
    }

    @Test
    void symbolTableIsACopyWithTheSameContent() throws InterpreterException {
        ProgramState child = fork(new NothingBurgerStatement());
        assertNotSame(parent.getSymbolTable(), child.getSymbolTable());
        assertEquals(parent.getSymbolTable().toMap(), child.getSymbolTable().toMap());
    }

    @Test
    void executionStackIsNewAndHoldsOnlyTheForkedStatement() throws InterpreterException {
        IStatement body = new PrintStatement(num(1));
        ProgramState child = fork(body);
        assertNotSame(parent.getExecutionStack(), child.getExecutionStack());
        assertEquals(1, child.getExecutionStack().size());
        assertSame(body, child.getExecutionStack().peek());
        assertSame(body, child.getOriginalProgram());
    }

    @Test
    void forkDoesNotChangeTheParentStack() throws InterpreterException {
        IStatement rest = new PrintStatement(num(2));
        parent.getExecutionStack().push(rest);
        fork(new PrintStatement(num(1)));
        assertEquals(1, parent.getExecutionStack().size());
        assertSame(rest, parent.getExecutionStack().peek());
    }

    @Test
    void assignmentInTheChildIsNotSeenByTheParent() throws InterpreterException {
        ProgramState child = fork(new AssignmentStatement("v", num(32)));
        child.oneStep();
        assertEquals(new ToyIntegerValue(32), child.getSymbolTable().lookup("v"));
        assertEquals(new ToyIntegerValue(0), parent.getSymbolTable().lookup("v"));
    }

    @Test
    void assignmentInTheParentIsNotSeenByTheChild() throws InterpreterException {
        ProgramState child = fork(new NothingBurgerStatement());
        new AssignmentStatement("v", num(10)).execute(parent);
        assertEquals(new ToyIntegerValue(0), child.getSymbolTable().lookup("v"));
    }

    @Test
    void variableDeclaredInTheChildIsNotSeenByTheParent() throws InterpreterException {
        ProgramState child = fork(new ObjectDeclarationStatement("w", new ToyIntegerType()));
        child.oneStep();
        assertTrue(child.getSymbolTable().containsKey("w"));
        assertFalse(parent.getSymbolTable().containsKey("w"));
    }

    @Test
    void heapWriteInTheChildIsSeenByTheParent() throws InterpreterException {
        new ObjectDeclarationStatement("a", new ToyReferenceType(new ToyIntegerType())).execute(parent);
        new NewStatement("a", num(22)).execute(parent);
        ProgramState child = fork(new WriteHeapStatement("a", num(30)));
        child.oneStep();
        assertEquals(new ToyIntegerValue(30), parent.getHeap().get(1));
    }

    @Test
    void printInTheChildIsSeenInTheParentOut() throws InterpreterException {
        ProgramState child = fork(new PrintStatement(num(7)));
        child.oneStep();
        assertEquals(new ToyIntegerValue(7), parent.getSystemOut().get(0));
    }

    @Test
    void oneStepOnAForkReturnsTheChild() throws InterpreterException {
        IStatement body = new PrintStatement(num(1));
        parent.getExecutionStack().push(new ForkStatement(body));
        ProgramState child = parent.oneStep().orElseThrow();
        assertSame(body, child.getExecutionStack().peek());
        assertFalse(parent.isWorking());
    }

    @Test
    void nestedForkCreatesAGrandchildWithAThirdId() throws InterpreterException {
        ProgramState child = fork(new ForkStatement(new NothingBurgerStatement()));
        ProgramState grandchild = child.oneStep().orElseThrow();
        assertNotEquals(parent.getId(), grandchild.getId());
        assertNotEquals(child.getId(), grandchild.getId());
        assertSame(parent.getHeap(), grandchild.getHeap());
    }

    @Test
    void eachForkCreatesADifferentChild() throws InterpreterException {
        ForkStatement statement = new ForkStatement(new NothingBurgerStatement());
        ProgramState first = statement.execute(parent).orElseThrow();
        ProgramState second = statement.execute(parent).orElseThrow();
        assertNotSame(first, second);
        assertNotEquals(first.getId(), second.getId());
    }

    @Test
    void toStringWrapsTheForkedStatement() {
        assertEquals("fork(print(1))", new ForkStatement(new PrintStatement(num(1))).toString());
    }

    @Test
    void toStringInsideACompoundStatement() {
        IStatement s = new CompoundStatement(new ForkStatement(new PrintStatement(num(1))), new PrintStatement(num(2)));
        assertEquals("fork(print(1)); print(2)", s.toString());
    }
}
