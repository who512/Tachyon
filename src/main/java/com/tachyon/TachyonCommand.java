package com.tachyon;

import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

/**
 * 服务端命令：/tachyon status | stats | reload | profile | reset
 * status 打印当前生效的优化项；stats 打印合并线程的统计；reload 重读 config/tachyon.properties；
 * profile 切换优化档位（custom/performance/balanced/quality）并写盘；reset 恢复出厂默认。
 */
public final class TachyonCommand {
    private TachyonCommand() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(CommandManager.literal("tachyon")
                        .then(CommandManager.literal("status").executes(TachyonCommand::status))
                        .then(CommandManager.literal("stats").executes(TachyonCommand::stats))
                        .then(CommandManager.literal("reload").executes(TachyonCommand::reload))
                        .then(CommandManager.literal("reset").executes(TachyonCommand::reset))
                        .then(CommandManager.literal("profile")
                                .then(CommandManager.literal("custom").executes(ctx -> profile(ctx, TachyonConfig.PROFILE_CUSTOM)))
                                .then(CommandManager.literal("performance").executes(ctx -> profile(ctx, TachyonConfig.PROFILE_PERFORMANCE)))
                                .then(CommandManager.literal("balanced").executes(ctx -> profile(ctx, TachyonConfig.PROFILE_BALANCED)))
                                .then(CommandManager.literal("quality").executes(ctx -> profile(ctx, TachyonConfig.PROFILE_QUALITY))))));
    }

    private static int reset(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        TachyonConfig.resetToDefaults();
        source.sendFeedback(() -> Text.literal("[Tachyon] 已重置为默认配置: " + TachyonConfig.describe()), false);
        return 1;
    }

    private static int profile(CommandContext<ServerCommandSource> context, String name) {
        ServerCommandSource source = context.getSource();
        if (TachyonConfig.setProfile(name)) {
            source.sendFeedback(() -> Text.literal("[Tachyon] 档位已切换为 " + name + ": " + TachyonConfig.describe()), false);
        } else {
            source.sendFeedback(() -> Text.literal("[Tachyon] 未知档位: " + name + " (可选 custom/performance/balanced/quality)"), false);
        }
        return 1;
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
