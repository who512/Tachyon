package com.tachyon.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.option.VideoOptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/**
 * 客户端入口：在「视频设置」界面左下角注入一个「Tachyon 设置...」按钮，
 * 点击进入 Tachyon 自己的图形化配置界面。
 */
public final class TachyonClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof VideoOptionsScreen) {
                ButtonWidget button = ButtonWidget.builder(Text.literal("Tachyon 设置..."),
                                b -> client.setScreen(new TachyonConfigScreen(screen, 0)))
                        .dimensions(8, scaledHeight - 28, 110, 20)
                        .build();
                Screens.getButtons(screen).add(button);
            }
        });
    }
}
