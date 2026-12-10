package fun.bm.lophine.carpet.command;

import fun.bm.morninggloryclip.annotation.ExtendModule;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * One request object crosses native admission and exactly one native entity task.
 */
@ExtendModule(module = "carpet", part = "carpet")
public final class CarpetCommandRequest {
    @ExtendModule(module = "carpet", part = "carpet")
    private enum Phase {ADMITTING, QUEUED, RUNNING, COMPLETED}

    @ExtendModule(module = "carpet", part = "carpet")
    public record Result(String id, int returnValue, String error, List<String> output) {
        public Result {
            output = List.copyOf(output);
        }
    }

    private final String id;
    private final Consumer<Result> completion;
    private final List<String> output = new ArrayList<>();
    private Phase phase = Phase.ADMITTING;
    private int returnValue;
    private boolean resultSeen;
    private String error;
    private int capturedCharacters;

    public CarpetCommandRequest(String id, Consumer<Result> completion) {
        this.id = Objects.requireNonNull(id);
        this.completion = Objects.requireNonNull(completion);
    }

    public synchronized boolean queued() {
        if (phase != Phase.ADMITTING) return false;
        phase = Phase.QUEUED;
        return true;
    }

    public void rejectIfUnscheduled() {
        Result terminal;
        synchronized (this) {
            if (phase != Phase.ADMITTING) return;
            terminal = terminal("Native command admission rejected this request before scheduling.");
        }
        completion.accept(terminal);
    }

    public void retire() {
        Result terminal;
        synchronized (this) {
            // The native scheduler promises run OR retired; a running command owns completion.
            if (phase == Phase.COMPLETED || phase == Phase.RUNNING) return;
            terminal = terminal("Player retired before native command execution.");
        }
        completion.accept(terminal);
    }

    public void execute(Runnable nativeCommand) {
        synchronized (this) {
            if (phase != Phase.QUEUED) return;
            phase = Phase.RUNNING;
        }
        try {
            nativeCommand.run();
        } catch (RuntimeException | Error failure) {
            failure("Native command execution failed: " + failure.getClass().getSimpleName());
            throw failure;
        } finally {
            Result terminal;
            synchronized (this) {
                terminal = terminal(!resultSeen && error == null ? "Native command returned without a synchronous result." : null);
            }
            completion.accept(terminal);
        }
    }

    public synchronized void result(boolean success, int result) {
        if (phase != Phase.RUNNING) return;
        resultSeen = true;
        returnValue = result;
        if (!success && error == null) error = "Native command failed.";
    }

    public synchronized void output(String text) {
        if (phase != Phase.RUNNING) return;
        // Keep the resulting custom payload below its native size limit, including UTF-8 expansion.
        int encodedLength = 0;
        for (int index = 0; index < text.length() && encodedLength <= 60000; index++) {
            char ch = text.charAt(index);
            encodedLength += ch >= 1 && ch <= 127 ? 1 : ch <= 2047 ? 2 : 3;
        }
        // Each NBT StringTag uses modified UTF with an unsigned-short byte limit.
        if (output.size() >= 256 || encodedLength > 60000 || text.length() > 262144 - capturedCharacters) {
            if (error == null) error = "Native command output exceeded the Carpet capture limit.";
            return;
        }
        output.add(text);
        capturedCharacters += text.length();
    }

    public synchronized void failure(String message) {
        if (phase != Phase.COMPLETED && error == null)
            error = message.length() > 2000 ? message.substring(0, 2000) : message;
    }

    private Result terminal(String fallbackError) {
        phase = Phase.COMPLETED;
        return new Result(id, returnValue, error == null ? fallbackError : error, output);
    }
}
