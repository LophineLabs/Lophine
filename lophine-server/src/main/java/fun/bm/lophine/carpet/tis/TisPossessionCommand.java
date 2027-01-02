// SPDX-License-Identifier: LGPL-3.0-or-later
// Adapted from Carpet TIS Addition, copyright 2026 Fallen_Breath and contributors.
package fun.bm.lophine.carpet.tis;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import fun.bm.lophine.carpet.CarpetCommandPermissions;
import fun.bm.lophine.carpet.config.modules.GeneralCompatConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;

import java.util.concurrent.CompletionException;

public final class TisPossessionCommand {
    private TisPossessionCommand() {
    }

    static Component message(String key, String fallback, Object... args) {
        return Component.translatableWithFallback("carpettisaddition.command.possession." + key, fallback, args);
    }

    static Component detachCommand() {
        String command = "/possession detach";
        return Component.literal(command).withStyle(style -> style.withColor(ChatFormatting.GRAY)
                .withClickEvent(new ClickEvent.SuggestCommand(command)));
    }

    static CompletionException error(String key, String fallback, Object... args) {
        return new CompletionException(new SimpleCommandExceptionType(message("error." + key, fallback, args)).create());
    }

    public static boolean enabled(CommandSourceStack source) {
        return CarpetCommandPermissions.canUse(source, GeneralCompatConfig.commandPossession);
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(root("possession"));
        dispatcher.register(root("possess").then(targetArgument()));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> targetArgument() {
        return Commands.argument("player", StringArgumentType.word())
                .suggests((context, builder) -> SuggestionContext.suggest(
                        context.getSource().getServer().getCarpetFakePlayers().players.stream()
                                .filter(player -> player.carpetPlacementReady)
                                .map(player -> player.getGameProfile().name()), builder))
                .executes(TisPossessionCommand::attach);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> root(String name) {
        return Commands.literal(name)
                .requires(TisPossessionCommand::enabled)
                .then(Commands.literal("attach").then(targetArgument()))
                .then(Commands.literal("detach").executes(context -> {
                    var account = context.getSource().getPlayerOrException();
                    if (TisPossession.detach(account)) return 1;
                    context.getSource().sendFailure(message("error.not_attached", "You are not attached to a fake player"));
                    return 0;
                }));
    }

    public static int attach(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        var source = context.getSource();
        var account = source.getPlayerOrException();
        if (account.isFakePlayer()) {
            source.sendFailure(message("error.fake_player_cannot_attach", "Fake players cannot use possession"));
            return 0;
        }
        var fake = source.getServer().getCarpetFakePlayers().getBotByName(StringArgumentType.getString(context, "player"));
        if (fake == null || !fake.carpetPlacementReady) {
            source.sendFailure(message("error.target_must_be_fake", "The target must be an online Carpet fake player"));
            return 0;
        }
        return TisCommandContinuations.complete(source, 1, () -> TisPossession.attach(source, account, fake), null, () -> {
        });
    }
}
