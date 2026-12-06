package interpreter.model.statement;

import interpreter.exceptions.InterpreterException;
import interpreter.model.ProgramState;

import java.util.Optional;

public interface IStatement {
    public Optional<ProgramState> execute(ProgramState programState) throws InterpreterException;
}
