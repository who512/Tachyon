package com.tachyon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** 26.2+：切换界面方法改名为 Minecraft#setScreenAndShow。 */
public final class GuiCompat {
    private GuiCompat() {}

    public static void open(Minecraft client, Screen screen) {
        client.setScreenAndShow(screen);
    }
}
