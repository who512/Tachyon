package com.tachyon.client;

import com.tachyon.compat.ScreenClickHook;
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
 * 3) Sodium 的 VideoSettingsScreen（按类名识别，不产生编译依赖）
 *
 * 已知问题：Sodium 的页面列表（PageListWidget）占据左侧整列，点击会先被它吃掉，
 * 导致按钮“看得见点不动”。因此除了把按钮加入渲染列表，还用 ScreenMouseEvents.allowMouseClick
 * 在按钮矩形范围内优先接管左键（返回 false 吞掉点击）。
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
            Runnable open = () -> client.setScreen(new TachyonConfigScreen(screen, 0));

            ButtonWidget button = ButtonWidget.builder(Text.literal("Tachyon 设置..."), b -> open.run())
                    .dimensions(BTN_X, btnY, BTN_W, BTN_H)
                    .build();
            Screens.getButtons(screen).add(button);

            // 点击优先权：范围内左键直接打开设置界面，不让下层控件（如 Sodium 的页列表）抢走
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
