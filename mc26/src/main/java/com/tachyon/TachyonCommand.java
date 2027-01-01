package com.tachyon;

import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/**
 * 服务端命令：/tachyon status | stats | reload（Mojang 映射版 26.x）
 */
public final class TachyonCommand {
    private TachyonCommand() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("tachyon")
                        .then(Commands.literal("status").executes(TachyonCommand::status))
                        .then(Commands.literal("stats").executes(TachyonCommand::stats))
                        .then(Commands.literal("reload").executes(TachyonCommand::reload))));
    }

    private static int status(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        source.sendSuccess(() -> Component.literal("[Tachyon] v" + Tachyon.VERSION), false);
        source.sendSuccess(() -> Component.literal("[Tachyon] " + TachyonConfig.describe()), false);
        return 1;
    }

    private static int stats(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        source.sendSuccess(() -> Component.literal("[Tachyon] 合并统计: " + ModChannel.stats()), false);
        return 1;
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        TachyonConfig.reload();
        source.sendSuccess(() -> Component.literal("[Tachyon] 配置已重载: " + TachyonConfig.describe()), false);
        return 1;
    }
}
