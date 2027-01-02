package com.tachyon;

import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/**
 * 服务端命令：/tachyon status | stats | reload | profile | reset（Mojang 映射版 26.x）
 */
public final class TachyonCommand {
    private TachyonCommand() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("tachyon")
                        .then(Commands.literal("status").executes(TachyonCommand::status))
                        .then(Commands.literal("stats").executes(TachyonCommand::stats))
                        .then(Commands.literal("reload").executes(TachyonCommand::reload))
                        .then(Commands.literal("reset").executes(TachyonCommand::reset))
                        .then(Commands.literal("profile")
                                .then(Commands.literal("custom").executes(ctx -> profile(ctx, TachyonConfig.PROFILE_CUSTOM)))
                                .then(Commands.literal("performance").executes(ctx -> profile(ctx, TachyonConfig.PROFILE_PERFORMANCE)))
                                .then(Commands.literal("balanced").executes(ctx -> profile(ctx, TachyonConfig.PROFILE_BALANCED)))
                                .then(Commands.literal("quality").executes(ctx -> profile(ctx, TachyonConfig.PROFILE_QUALITY))))));
    }

    private static int reset(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        TachyonConfig.resetToDefaults();
        source.sendSuccess(() -> Component.literal("[Tachyon] 已重置为默认配置: " + TachyonConfig.describe()), false);
        return 1;
    }

    private static int profile(CommandContext<CommandSourceStack> context, String name) {
        CommandSourceStack source = context.getSource();
        if (TachyonConfig.setProfile(name)) {
            source.sendSuccess(() -> Component.literal("[Tachyon] 档位已切换为 " + name + ": " + TachyonConfig.describe()), false);
        } else {
            source.sendSuccess(() -> Component.literal("[Tachyon] 未知档位: " + name + " (可选 custom/performance/balanced/quality)"), false);
        }
        return 1;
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
