package com.tachyon.client;

import com.tachyon.GuiCompat;
import com.tachyon.TachyonConfig;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;

/**
 * Tachyon 图形化设置界面（26.x Mojang 映射版）：
 * 4 页分栏展示所有开关：开关用按钮切换，数值用滑条拖动，改动即时写入配置。
 */
public class TachyonConfigScreen extends Screen {
    private static final String[] PAGE_NAMES = {
            "客户端·渲染", "客户端·节流", "服务端·合并", "服务端·跳刻与区块"
    };
    private static final int WIDGET_W = 150;
    private static final int ROW_H = 24;
    private static final int TOP = 38;

    private final Screen parent;
    private final int page;
    private int index;
    private int leftX;
    private int rightX;

    public TachyonConfigScreen(Screen parent, int page) {
        super(Component.literal("Tachyon 设置 - " + PAGE_NAMES[Math.floorMod(page, PAGE_NAMES.length)]));
        this.parent = parent;
        this.page = Math.floorMod(page, PAGE_NAMES.length);
    }

    @Override
    protected void init() {
        this.leftX = this.width / 2 - WIDGET_W - 4;
        this.rightX = this.width / 2 + 4;
        this.index = 0;

        switch (this.page) {
            case 0 -> {
                toggle("粒子距离裁剪", () -> TachyonConfig.particleCulling, v -> TachyonConfig.particleCulling = v);
                slider("粒子最大距离", 8, 128, TachyonConfig.particleMaxDistance, false, "格",
                        () -> TachyonConfig.particleMaxDistance, v -> TachyonConfig.particleMaxDistance = v);
                toggle("雨雪粒子降密", () -> TachyonConfig.weatherParticleThinning, v -> TachyonConfig.weatherParticleThinning = v);
                slider("天气粒子倍率", 0.05, 1.0, TachyonConfig.weatherDensityMultiplier, false, "",
                        () -> TachyonConfig.weatherDensityMultiplier, v -> TachyonConfig.weatherDensityMultiplier = v);
                toggle("实体渲染裁剪", () -> TachyonConfig.entityRenderCulling, v -> TachyonConfig.entityRenderCulling = v);
                slider("实体渲染距离", 16, 160, TachyonConfig.entityRenderMaxDistance, false, "格",
                        () -> TachyonConfig.entityRenderMaxDistance, v -> TachyonConfig.entityRenderMaxDistance = v);
                toggle("方块实体渲染裁剪", () -> TachyonConfig.blockEntityRenderCulling, v -> TachyonConfig.blockEntityRenderCulling = v);
                slider("方块实体渲染距离", 16, 160, TachyonConfig.blockEntityRenderMaxDistance, false, "格",
                        () -> TachyonConfig.blockEntityRenderMaxDistance, v -> TachyonConfig.blockEntityRenderMaxDistance = v);
                toggle("树叶内面剔除(实验)", () -> TachyonConfig.leavesFaceCulling, v -> TachyonConfig.leavesFaceCulling = v);
            }
            case 1 -> {
                toggle("全局粒子上限", () -> TachyonConfig.particleCap, v -> TachyonConfig.particleCap = v);
                slider("每刻粒子上限", 64, 2048, TachyonConfig.particleMaxPerTick, true, "/刻",
                        () -> TachyonConfig.particleMaxPerTick, v -> TachyonConfig.particleMaxPerTick = (int) v);
                toggle("音效节流", () -> TachyonConfig.soundThrottling, v -> TachyonConfig.soundThrottling = v);
                slider("每刻音效上限", 4, 128, TachyonConfig.soundMaxPerTick, true, "/刻",
                        () -> TachyonConfig.soundMaxPerTick, v -> TachyonConfig.soundMaxPerTick = (int) v);
                toggle("音效距离裁剪", () -> TachyonConfig.soundDistanceCulling, v -> TachyonConfig.soundDistanceCulling = v);
                slider("音效最大距离", 16, 128, TachyonConfig.soundMaxDistance, false, "格",
                        () -> TachyonConfig.soundMaxDistance, v -> TachyonConfig.soundMaxDistance = v);
            }
            case 2 -> {
                toggle("经验球合并", () -> TachyonConfig.xpMerge, v -> TachyonConfig.xpMerge = v);
                toggle("掉落物合并", () -> TachyonConfig.itemMerge, v -> TachyonConfig.itemMerge = v);
                slider("掉落物合并半径", 0.5, 4.0, TachyonConfig.itemMergeRadius, false, "格",
                        () -> TachyonConfig.itemMergeRadius, v -> TachyonConfig.itemMergeRadius = v);
                slider("合并检查间隔", 5, 100, TachyonConfig.mergeCheckInterval, true, "刻",
                        () -> TachyonConfig.mergeCheckInterval, v -> TachyonConfig.mergeCheckInterval = (int) v);
                toggle("异步合并(工作线程)", () -> TachyonConfig.asyncMerge, v -> TachyonConfig.asyncMerge = v);
                slider("工作线程数", 1, 8, TachyonConfig.workerThreads, true, "",
                        () -> TachyonConfig.workerThreads, v -> TachyonConfig.workerThreads = (int) v);
            }
            default -> {
                toggle("掉落物跳刻", () -> TachyonConfig.itemTickThrottling, v -> TachyonConfig.itemTickThrottling = v);
                slider("掉落物跳刻距离", 16, 128, TachyonConfig.itemTickMaxDistance, false, "格",
                        () -> TachyonConfig.itemTickMaxDistance, v -> TachyonConfig.itemTickMaxDistance = v);
                slider("掉落物跳刻除数", 1, 8, TachyonConfig.itemTickSkipDivisor, true, "刻",
                        () -> TachyonConfig.itemTickSkipDivisor, v -> TachyonConfig.itemTickSkipDivisor = (int) v);
                toggle("生物AI跳刻", () -> TachyonConfig.entityAiCulling, v -> TachyonConfig.entityAiCulling = v);
                slider("生物AI跳刻距离", 16, 128, TachyonConfig.entityAiMaxDistance, false, "格",
                        () -> TachyonConfig.entityAiMaxDistance, v -> TachyonConfig.entityAiMaxDistance = v);
                slider("生物AI跳刻除数", 1, 8, TachyonConfig.entityAiSkipDivisor, true, "刻",
                        () -> TachyonConfig.entityAiSkipDivisor, v -> TachyonConfig.entityAiSkipDivisor = (int) v);
                toggle("远处生物休眠", () -> TachyonConfig.entityTickHibernation, v -> TachyonConfig.entityTickHibernation = v);
                slider("生物休眠距离", 32, 384, TachyonConfig.entityHibernateDistance, false, "格",
                        () -> TachyonConfig.entityHibernateDistance, v -> TachyonConfig.entityHibernateDistance = v);
                toggle("始终加载区块", () -> TachyonConfig.alwaysLoadChunks, v -> TachyonConfig.alwaysLoadChunks = v);
                slider("始终加载半径", 0, 16, TachyonConfig.alwaysLoadRadius, true, "区块",
                        () -> TachyonConfig.alwaysLoadRadius, v -> TachyonConfig.alwaysLoadRadius = (int) v);
            }
        }

        int footerY = this.height - 28;
        this.addRenderableWidget(Button.builder(Component.literal("◀ 上一页"), b ->
                        GuiCompat.open(this.minecraft, new TachyonConfigScreen(this.parent, this.page - 1)))
                .bounds(this.leftX, footerY, 90, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("下一页 ▶"), b ->
                        GuiCompat.open(this.minecraft, new TachyonConfigScreen(this.parent, this.page + 1)))
                .bounds(this.rightX + WIDGET_W - 90, footerY, 90, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("完成"), b -> {
            TachyonConfig.save();
            GuiCompat.open(this.minecraft, this.parent);
        }).bounds(this.width / 2 - 40, footerY, 80, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("重置为默认"), b -> {
            TachyonConfig.resetToDefaults();
            GuiCompat.open(this.minecraft, new TachyonConfigScreen(this.parent, this.page));
        }).bounds(this.width / 2 - 50, footerY - 22, 100, 20).build());
    }

    private int nextX() {
        return (this.index % 2 == 0) ? this.leftX : this.rightX;
    }

    private int nextY() {
        return TOP + (this.index / 2) * ROW_H;
    }

    private void toggle(String label, BooleanSupplier getter, Consumer<Boolean> setter) {
        int x = this.nextX();
        int y = this.nextY();
        this.index++;
        Button button = Button.builder(toggleText(label, getter.getAsBoolean()), b -> {
            setter.accept(!getter.getAsBoolean());
            TachyonConfig.save();
            b.setMessage(toggleText(label, getter.getAsBoolean()));
        }).bounds(x, y, WIDGET_W, 20).build();
        this.addRenderableWidget(button);
    }

    private static Component toggleText(String label, boolean on) {
        return Component.literal(label + ": " + (on ? "§a开" : "§c关"));
    }

    private void slider(String label, double min, double max, double current, boolean integer, String unit,
                        DoubleSupplier getter, DoubleConsumer setter) {
        int x = this.nextX();
        int y = this.nextY();
        this.index++;
        this.addRenderableWidget(new TachyonSlider(x, y, WIDGET_W, 20, label, min, max, current,
                integer, unit, getter, setter));
    }

    @Override
    public void onClose() {
        TachyonConfig.save();
        if (this.minecraft != null) {
            GuiCompat.open(this.minecraft, this.parent);
        }
    }

    /** 通用滑条：显示 标签: 当前值单位，拖动后写入配置并保存。 */
    private static final class TachyonSlider extends AbstractSliderButton {
        private final String label;
        private final double min;
        private final double max;
        private final boolean integer;
        private final String unit;
        private final DoubleSupplier getter;
        private final DoubleConsumer setter;

        TachyonSlider(int x, int y, int w, int h, String label, double min, double max, double current,
                      boolean integer, String unit, DoubleSupplier getter, DoubleConsumer setter) {
            super(x, y, w, h, Component.literal(label), normalize(current, min, max));
            this.label = label;
            this.min = min;
            this.max = max;
            this.integer = integer;
            this.unit = unit;
            this.getter = getter;
            this.setter = setter;
            this.updateMessage();
        }

        private static double normalize(double value, double min, double max) {
            if (max <= min) {
                return 0.0;
            }
            return Math.max(0.0, Math.min(1.0, (value - min) / (max - min)));
        }

        private double currentValue() {
            double actual = this.min + this.value * (this.max - this.min);
            if (this.integer) {
                actual = Math.round(actual);
            }
            return actual;
        }

        @Override
        protected void updateMessage() {
            if (this.label == null) {
                this.setMessage(Component.empty());
                return;
            }
            String shown = this.integer ? String.valueOf((long) this.currentValue())
                    : String.format("%.2f", this.currentValue());
            this.setMessage(Component.literal(this.label + ": " + shown + this.unit));
        }

        @Override
        protected void applyValue() {
            if (this.setter == null) {
                return;
            }
            this.setter.accept(this.currentValue());
            TachyonConfig.save();
        }
    }
}
