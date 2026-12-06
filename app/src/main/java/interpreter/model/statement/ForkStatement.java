package interpreter.model.statement;

import interpreter.exceptions.InterpreterException;
import interpreter.model.ProgramState;
import interpreter.model.adt.ToyStack;

import java.util.Optional;

public class ForkStatement implements IStatement {
    private final IStatement threadStatement;

    public ForkStatement(IStatement threadStatement) {
        this.threadStatement = threadStatement;
    }

    @Override
    public Optional<ProgramState> execute(ProgramState programState) throws InterpreterException {
        return Optional.of(new ProgramState(
                new ToyStack<>(),
                programState.getSymbolTable().copy(),
                programState.getSystemOut(),
                programState.getFileTable(),
                programState.getHeap(),
                this.threadStatement
        ));
    }

    @Override
    public String toString() {
        return "fork(" + this.threadStatement + ")";
    }
}
