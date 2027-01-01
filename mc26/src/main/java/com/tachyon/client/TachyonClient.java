package com.tachyon.client;

import com.tachyon.GuiCompat;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.network.chat.Component;

/**
 * 客户端入口（26.x）：把「Tachyon 设置...」按钮挂到选项相关界面左下角。
 * 挂载点：原版 VideoSettingsScreen、原版 OptionsScreen，以及按类名识别的 Sodium 设置界面。
 */
public final class TachyonClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!shouldAttach(screen)) {
                return;
            }
            Button button = Button.builder(Component.literal("Tachyon 设置..."),
                            b -> GuiCompat.open(client, new TachyonConfigScreen(screen, 0)))
                    .bounds(8, scaledHeight - 28, 110, 20)
                    .build();
            Screens.getWidgets(screen).add(button);
        });
    }

    private static boolean shouldAttach(Screen screen) {
        if (screen instanceof VideoSettingsScreen || screen instanceof OptionsScreen) {
            return true;
        }
        String name = screen.getClass().getName();
        return name.startsWith("net.caffeinemc.mods.sodium.")
                && (name.endsWith("VideoSettingsScreen") || name.endsWith("SodiumOptionsScreen"));
    }
}
