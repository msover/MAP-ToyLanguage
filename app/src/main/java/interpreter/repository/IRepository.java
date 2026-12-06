package interpreter.repository;

import interpreter.model.ProgramState;

import java.util.List;

public interface IRepository {
    public List<ProgramState> getProgramStates();

    public void setProgramStates(List<ProgramState> other);

    public String logProgramStateExecution(ProgramState programState);
}
