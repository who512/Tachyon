package com.tachyon;

import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

/**
 * 服务端命令：/tachyon status | stats | reload
 * status 打印当前生效的优化项；stats 打印合并线程的统计；reload 重读 config/tachyon.properties。
 */
public final class TachyonCommand {
    private TachyonCommand() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(CommandManager.literal("tachyon")
                        .then(CommandManager.literal("status").executes(TachyonCommand::status))
                        .then(CommandManager.literal("stats").executes(TachyonCommand::stats))
                        .then(CommandManager.literal("reload").executes(TachyonCommand::reload))));
    }

    private static int status(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        source.sendFeedback(() -> Text.literal("[Tachyon] v" + Tachyon.VERSION), false);
        source.sendFeedback(() -> Text.literal("[Tachyon] " + TachyonConfig.describe()), false);
        return 1;
    }

    private static int stats(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        source.sendFeedback(() -> Text.literal("[Tachyon] 合并统计: " + ModChannel.stats()), false);
        return 1;
    }

    private static int reload(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        TachyonConfig.reload();
        source.sendFeedback(() -> Text.literal("[Tachyon] 配置已重载: " + TachyonConfig.describe()), false);
        return 1;
    }
}
