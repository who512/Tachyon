package com.tachyon.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.option.VideoOptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/**
 * 客户端入口：把「Tachyon 设置...」按钮挂到选项相关界面左下角。
 *
 * 挂载点：
 * 1) 原版「视频设置」VideoOptionsScreen
 * 2) 原版「选项」OptionsScreen（Sodium 会把“视频设置”按钮重定向到它自己的界面，此时这里仍然可达）
 * 3) Sodium 的 VideoSettingsScreen（按类名识别，不产生编译依赖；Sodium 的界面基于原版
 *    Screen.addRenderableWidget 渲染，所以 Fabric 的按钮列表追加对它有效）
 */
public final class TachyonClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!shouldAttach(screen)) {
                return;
            }
            ButtonWidget button = ButtonWidget.builder(Text.literal("Tachyon 设置..."),
                            b -> client.setScreen(new TachyonConfigScreen(screen, 0)))
                    .dimensions(8, scaledHeight - 28, 110, 20)
                    .build();
            Screens.getButtons(screen).add(button);
        });
    }

    private static boolean shouldAttach(Screen screen) {
        if (screen instanceof VideoOptionsScreen || screen instanceof OptionsScreen) {
            return true;
        }
        return isSodiumScreen(screen);
    }

    /** 兼容 Sodium：识别它替换原版视频设置的界面类，不写死编译期依赖。 */
    private static boolean isSodiumScreen(Screen screen) {
        String name = screen.getClass().getName();
        return name.startsWith("net.caffeinemc.mods.sodium.")
                && (name.endsWith("VideoSettingsScreen") || name.endsWith("SodiumOptionsScreen"));
    }
}
