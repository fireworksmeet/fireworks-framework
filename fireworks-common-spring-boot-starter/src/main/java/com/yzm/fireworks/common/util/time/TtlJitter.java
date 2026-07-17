package com.yzm.fireworks.common.util.time;

import lombok.experimental.UtilityClass;

import java.util.concurrent.ThreadLocalRandom;

/**
 * 缓存 TTL 抖动：避免同批写入的键在同一时刻集体过期（缓存雪崩）。
 * <p>
 * 提供两个方向，按"缓存寿命是否受权威来源约束"选择：
 * <ul>
 *     <li>{@link #shorten(long)}：只在 {@code [ttl*(1-ratio), ttl]} 内缩短。
 *         用于<b>寿命有硬上限</b>的数据（权限快照、本人信息、会话）——缓存不能比它的权威来源
 *         （accessToken / 会话行）活得更久，否则会出现"令牌已失效、缓存仍放行"的越权窗口；</li>
 *     <li>{@link #extend(long)}：只在 {@code [ttl, ttl*(1+ratio)]} 内延长。
 *         用于<b>没有权威寿命</b>的纯缓存（字典项等），失效靠显式删除而非 TTL。</li>
 * </ul>
 * 两个方向共用同一套计算，只差最终是减还是加。
 *
 * @author JYuan
 */
@UtilityClass
public class TtlJitter {

    /**
     * 默认抖动比例：最多 ±10%。
     */
    public static final double DEFAULT_RATIO = 0.1D;

    /**
     * 缩短 TTL（默认比例）。
     */
    public static long shorten(long ttl) {
        return shorten(ttl, DEFAULT_RATIO);
    }

    /**
     * 缩短 TTL：结果落在 {@code [ttl*(1-ratio), ttl]}，最小为 1。
     */
    public static long shorten(long ttl, double ratio) {
        return jitter(ttl, ratio, false);
    }

    /**
     * 延长 TTL（默认比例）。
     */
    public static long extend(long ttl) {
        return extend(ttl, DEFAULT_RATIO);
    }

    /**
     * 延长 TTL：结果落在 {@code [ttl, ttl*(1+ratio)]}，最小为 1。
     * <p>只用于没有权威寿命约束的缓存；有硬上限的数据请用 {@link #shorten(long)}。
     */
    public static long extend(long ttl, double ratio) {
        return jitter(ttl, ratio, true);
    }

    /**
     * 抖动核心：在 {@code [0, ttl*ratio]} 内取随机量，按方向加减。
     * <p>结果下限恒为 1（Redis 不接受 0 / 负 TTL），非法输入按 0 处理。
     */
    private static long jitter(long ttl, double ratio, boolean forward) {
        long base = Math.max(ttl, 0L);
        long maxJitter = (long) (base * clamp(ratio));
        if (maxJitter <= 0) {
            return Math.max(base, 1L);
        }
        long jitter = ThreadLocalRandom.current().nextLong(0, maxJitter + 1);
        return forward ? base + jitter : Math.max(1L, base - jitter);
    }

    private static double clamp(double ratio) {
        return Math.min(1D, Math.max(0D, ratio));
    }
}
