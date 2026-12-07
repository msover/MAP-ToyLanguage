package interpreter.controller;

import interpreter.exceptions.InterpreterException;
import interpreter.model.ProgramState;
import interpreter.model.value.IValue;
import interpreter.repository.IRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

public class Controller {
    private final IRepository repository;
    private final ArrayList<ProgramStateListener> listeners;
    private ExecutorService executor;

    public Controller(IRepository repository) {
        this.repository = repository;
        this.listeners = new ArrayList<>();
    }

    public void addListener(ProgramStateListener listener) {
        this.listeners.add(listener);
    }

    public void runUninterrupted() throws InterpreterException {
        this.executor = Executors.newFixedThreadPool(2);
        try {
            List<ProgramState> programStates = this.removeCompletedPrograms(this.repository.getProgramStates());
            while (!programStates.isEmpty()) {
                this.collectGarbage(programStates);
                this.oneStepAllPrograms(programStates);
                programStates = this.removeCompletedPrograms(this.repository.getProgramStates());
            }
        } catch (InterruptedException e) {
            throw new InterpreterException(e.getMessage());
        } finally {
            this.executor.shutdownNow();
        }

    }

    List<ProgramState> removeCompletedPrograms(List<ProgramState> programStates) {
        return programStates.stream()
                .filter(ProgramState::isWorking)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private void collectGarbage(List<ProgramState> programStates) {
        List<IValue> symbolTableValues = programStates.stream()
                .flatMap(programState -> programState.getSymbolTable().toMap().values().stream())
                .toList();

        var heap = programStates.getFirst().getHeap();
        heap.setContent(GarbageCollector.safe(GarbageCollector.getRootAddresses(symbolTableValues), heap.getContent()));
    }

    void oneStepAllPrograms(List<ProgramState> programStates) throws InterpreterException, InterruptedException {
        for (ProgramState programState : programStates) this.notifyListeners(programState);

        List<Callable<Optional<ProgramState>>> tasks = programStates.stream()
                .map(programState -> (Callable<Optional<ProgramState>>) programState::oneStep)
                .toList();

        List<Future<Optional<ProgramState>>> futures = this.executor.invokeAll(tasks);

        Optional<Throwable> failure = futures.stream()
                .filter(future -> future.state() == Future.State.FAILED)
                .map(Future::exceptionNow)
                .findFirst();
        if (failure.isPresent()) {
            if (failure.get() instanceof InterpreterException interpreterException) throw interpreterException;
            throw new InterpreterException("unexpected error: " + failure.get());
        }

        List<ProgramState> newStates = futures.stream()
                .map(Future::resultNow)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .toList();
        programStates.addAll(newStates);
        for (ProgramState programState : programStates) this.notifyListeners(programState);
        this.repository.setProgramStates(programStates);
    }

    private void notifyListeners(ProgramState programState) throws InterpreterException {
        for (ProgramStateListener listener : this.listeners) {
            listener.onStateChanged(programState);
        }
    }
}
