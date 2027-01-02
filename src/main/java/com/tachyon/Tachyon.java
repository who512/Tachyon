package com.tachyon;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Tachyon（快子）主入口。
 * 职责：加载配置 → 启动合并调度与工作线程 → 注册命令。
 */
public class Tachyon implements ModInitializer {
    public static final String MOD_ID = "tachyon";
    public static final String VERSION = "2.4.2-snapshot2";
    public static final Logger LOGGER = LoggerFactory.getLogger("Tachyon");

    @Override
    public void onInitialize() {
        TachyonConfig.loadOrCreate();
        LOGGER.info("[Tachyon] v{} {}", VERSION, TachyonConfig.describe());

        ModChannel.init();
        TachyonCommand.register();
    }
}
