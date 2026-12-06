package interpreter.model.statement;

import interpreter.exceptions.InterpreterException;
import interpreter.model.ProgramState;
import interpreter.model.expression.IExpression;

import java.util.Optional;

public class PrintStatement implements IStatement {

    private final IExpression expression;

    public PrintStatement(IExpression expression) {
        this.expression = expression;
    }

    @Override
    public Optional<ProgramState> execute(ProgramState programState) throws InterpreterException {
        programState.getSystemOut().append(this.expression.evaluate(programState.getSymbolTable(), programState.getHeap()));
        return Optional.empty();
    }

    @Override
    public String toString() {
        return "print(" + this.expression + ")";
    }
}
