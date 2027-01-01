package com.tachyon.client;

import com.tachyon.GuiCompat;
import com.tachyon.compat.ScreenClickHook;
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
 * 同 1.21.x 版：用 ScreenMouseEvents 在按钮矩形内接管左键，避免被下层控件（Sodium 页列表）抢走。
 */
public final class TachyonClient implements ClientModInitializer {
    private static final int BTN_X = 8;
    private static final int BTN_W = 110;
    private static final int BTN_H = 20;

    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!shouldAttach(screen)) {
                return;
            }
            final int btnY = scaledHeight - 28;
            Runnable open = () -> GuiCompat.open(client, new TachyonConfigScreen(screen, 0));

            Button button = Button.builder(Component.literal("Tachyon 设置..."), b -> open.run())
                    .bounds(BTN_X, btnY, BTN_W, BTN_H)
                    .build();
            Screens.getWidgets(screen).add(button);

            ScreenClickHook.register(screen, (mouseX, mouseY, buttonId) -> {
                if (buttonId == 0
                        && mouseX >= BTN_X && mouseX < BTN_X + BTN_W
                        && mouseY >= btnY && mouseY < btnY + BTN_H) {
                    open.run();
                    return false;
                }
                return true;
            });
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
