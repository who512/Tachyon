package com.tachyon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** 26.1.2：切换界面方法是 Minecraft#setScreen。 */
public final class GuiCompat {
    private GuiCompat() {}

    public static void open(Minecraft client, Screen screen) {
        client.setScreen(screen);
    }
}
