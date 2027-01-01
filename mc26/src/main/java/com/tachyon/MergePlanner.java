package com.tachyon;

import java.util.ArrayList;
import java.util.List;

/**
 * 纯数据 + 纯计算，可安全地跑在工作线程：
 * 输入是从主线程拍下的实体快照（id、坐标、物品 tag），
 * 输出是「哪两个实体可以合并」的配对列表，不触碰任何 Minecraft 对象。
 */
final class MergePlanner {
    enum Kind { XP, ITEM }

    /** 单个实体快照：只含值类型字段，工作线程只读。 */
    record Snap(int id, double x, double y, double z, String tag) {}

    /** 同一世界、同一类型的一批快照（radius 为该组的合并半径）。 */
    record Group(String worldKey, Kind kind, double radius, Snap[] snaps) {}

    /** 一对候选合并：主线程按 id 找回实体后还会重新校验。 */
    record Pair(String worldKey, Kind kind, int idA, int idB) {}

    record Plan(List<Pair> pairs) {
        static final Plan EMPTY = new Plan(List.of());
    }

    private MergePlanner() {}

    /**
     * O(n²) 邻近配对，贪心去重（每个实体每轮最多参与一次合并）。
     * 物品额外要求 tag 相同（同物品），经验球无 tag 限制。
     */
    static Plan plan(List<Group> groups) {
        List<Pair> pairs = new ArrayList<>();
        for (Group g : groups) {
            Snap[] s = g.snaps();
            if (s == null || s.length < 2) continue;
            double r2 = g.radius() * g.radius();
            boolean[] used = new boolean[s.length];
            for (int i = 0; i < s.length; i++) {
                if (used[i]) continue;
                Snap a = s[i];
                for (int j = i + 1; j < s.length; j++) {
                    if (used[j]) continue;
                    Snap b = s[j];
                    if (g.kind() == Kind.ITEM && !a.tag().equals(b.tag())) continue;
                    double dx = a.x() - b.x();
                    double dy = a.y() - b.y();
                    double dz = a.z() - b.z();
                    if (dx * dx + dy * dy + dz * dz <= r2) {
                        pairs.add(new Pair(g.worldKey(), g.kind(), a.id(), b.id()));
                        used[i] = true;
                        used[j] = true;
                        break;
                    }
                }
            }
        }
        return new Plan(pairs);
    }
}
