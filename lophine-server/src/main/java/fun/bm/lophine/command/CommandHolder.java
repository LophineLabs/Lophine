package fun.bm.lophine.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.logging.LogUtils;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.PaperCommands;
import org.bukkit.Bukkit;

import java.util.LinkedHashMap;
import java.util.Map;

public class CommandHolder {
    private static final Object LOCK = new Object();
    private static final Map<String, LiteralArgumentBuilder<CommandSourceStack>> commands = new LinkedHashMap<>();

    public static void registerCommand(LiteralArgumentBuilder<CommandSourceStack> command) {
        String name = command.getLiteral();
        synchronized (LOCK) {
            commands.remove(name);
            CommandDispatcher<CommandSourceStack> dispatcher = PaperCommands.INSTANCE.getDispatcherInternal();
            // Drop any command that already owns this label (for example the built-in tps registered by
            // PaperCommands.registerCommands) so this command overrides it instead of clashing when the
            // literal is added back to the dispatcher root.
            dispatcher.getRoot().removeCommand(name);
            dispatcher.register(command);
            commands.put(name, command);
        }
        updateOnlinePlayers();
    }

    public static void unregisterCommand(String name) {
        synchronized (LOCK) {
            commands.remove(name);
            CommandDispatcher<CommandSourceStack> dispatcher = PaperCommands.INSTANCE.getDispatcherInternal();
            dispatcher.getRoot().removeCommand(name);
        }
        updateOnlinePlayers();
    }

    public static void onReloadCommands() {
        try {
            synchronized (LOCK) {
                CommandDispatcher<CommandSourceStack> dispatcher = PaperCommands.INSTANCE.getDispatcherInternal();
                commands.forEach((name, command) -> {
                    dispatcher.getRoot().removeCommand(name);
                    dispatcher.register(command);
                });
            }
        } catch (Exception e) {
            LogUtils.getClassLogger().error("Failed to reload commands", e);
        }
    }

    private static void updateOnlinePlayers() {
        if (Bukkit.getServer() != null) {
            Bukkit.getOnlinePlayers().forEach(org.bukkit.entity.Player::updateCommands);
        }
    }
}
