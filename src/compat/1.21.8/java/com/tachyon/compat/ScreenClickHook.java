package com.tachyon.compat;

import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screen.Screen;

/** 1.21.8：AllowMouseClick 回调是 (screen, mouseX, mouseY, button)。 */
public final class ScreenClickHook {
    private ScreenClickHook() {}

    public interface Handler {
        /** 返回 false 表示吞掉这次点击；true 表示放行给界面原有控件 */
        boolean onClick(double mouseX, double mouseY, int button);
    }

    public static void register(Screen screen, Handler handler) {
        ScreenMouseEvents.allowMouseClick(screen).register((s, mouseX, mouseY, button) ->
                handler.onClick(mouseX, mouseY, button));
    }
}
