package interpreter.controller;

import interpreter.exceptions.InterpreterException;
import interpreter.model.ProgramState;
import interpreter.repository.IRepository;

import java.util.ArrayList;

public class Controller {

    private final IRepository repository;
    private final ArrayList<ProgramStateListener> listeners;

    public Controller(IRepository repository) {
        this.repository = repository;
        this.listeners = new ArrayList<>();
    }

    public void addListener(ProgramStateListener listener) {
        this.listeners.add(listener);
    }

    public void runUninterrupted() throws InterpreterException {
        ProgramState programState = this.repository.getProgramStates().getFirst();
        this.notifyListeners(programState);
        while (!programState.getExecutionStack().isEmpty()) {
            programState.oneStep();
            this.notifyListeners(programState);
            this.collectGarbage(programState);
            this.notifyListeners(programState);
        }
    }

    private void notifyListeners(ProgramState programState) throws InterpreterException {
        for (ProgramStateListener listener : this.listeners) {
            listener.onStateChanged(programState);
        }
    }

    private void collectGarbage(ProgramState programState) {
        var heap = programState.getHeap();
        heap.setContent(GarbageCollector.safe(
                GarbageCollector.getRootAddresses(
                        programState.getSymbolTable().toMap().values()), heap.getContent()));
    }
}
