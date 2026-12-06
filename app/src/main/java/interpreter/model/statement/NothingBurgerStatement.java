package interpreter.model.statement;

import interpreter.exceptions.InterpreterException;
import interpreter.model.ProgramState;

import java.util.Optional;

public class NothingBurgerStatement implements IStatement {

    @Override
    public Optional<ProgramState> execute(ProgramState programState) throws InterpreterException {
        return Optional.empty();
    }

    @Override
    public String toString() {
        return "nop";
    }
}
