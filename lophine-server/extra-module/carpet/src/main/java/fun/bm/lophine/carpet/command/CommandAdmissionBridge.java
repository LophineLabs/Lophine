package fun.bm.lophine.carpet.command;

import fun.bm.morninggloryclip.annotation.ExtendModule;

import java.util.concurrent.CompletableFuture;

@ExtendModule(module = "carpet", part = "carpet")
public interface CommandAdmissionBridge {
    CompletableFuture<CarpetCommandRequest.Result> carpet$runClientCommand(String id, String command);
}
