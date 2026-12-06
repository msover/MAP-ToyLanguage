package interpreter.repository;

import interpreter.model.ProgramState;

import java.util.ArrayList;
import java.util.List;

public class Repository implements IRepository {

    private ArrayList<ProgramState> programStates;

    public Repository(ProgramState programState) {
        this.programStates = new ArrayList<>();
        this.programStates.add(programState);
    }

    @Override
    public List<ProgramState> getProgramStates() {
        return new ArrayList<>(this.programStates);
    }

    @Override
    public void setProgramStates(List<ProgramState> other) {
        this.programStates = new ArrayList<>(other);
    }

    @Override
    public String logProgramStateExecution(ProgramState programState) {
        return programState.toLogString();
    }
}
