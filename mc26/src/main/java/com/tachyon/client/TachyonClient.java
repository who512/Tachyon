package com.tachyon.client;

import com.tachyon.GuiCompat;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.network.chat.Component;

/**
 * 客户端入口（26.x）：在「视频设置」界面左下角注入「Tachyon 设置...」按钮。
 */
public final class TachyonClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof VideoSettingsScreen) {
                Button button = Button.builder(Component.literal("Tachyon 设置..."),
                                b -> GuiCompat.open(client, new TachyonConfigScreen(screen, 0)))
                        .bounds(8, scaledHeight - 28, 110, 20)
                        .build();
                Screens.getWidgets(screen).add(button);
            }
        });
    }
}
