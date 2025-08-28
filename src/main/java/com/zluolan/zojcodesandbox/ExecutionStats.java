package com.zluolan.zojcodesandbox;

/**
 * 执行统计信息类
 * 用于存储代码执行的时间和内存信息
 */
public class ExecutionStats {
    private static final ThreadLocal<Stats> statsThreadLocal = new ThreadLocal<>();

    /**
     * 设置执行统计信息
     * @param time 执行时间(ms)
     * @param memory 内存使用(KB)
     */
    public static void setExecutionStats(long time, long memory) {
        Stats stats = new Stats();
        stats.time = time;
        stats.memory = memory;
        statsThreadLocal.set(stats);
    }

    /**
     * 获取执行统计信息
     * @return 统计信息
     */
    public static Stats getExecutionStats() {
        return statsThreadLocal.get();
    }

    /**
     * 清除执行统计信息
     */
    public static void clear() {
        statsThreadLocal.remove();
    }

    /**
     * 统计信息内部类
     */
    public static class Stats {
        private long time;    // 执行时间(ms)
        private long memory;  // 内存使用(KB)

        public long getTime() {
            return time;
        }

        public long getMemory() {
            return memory;
        }
    }
}