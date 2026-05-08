package com.pjh.webmaker.monitor;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class MonitorContextHolder {

    /**
     * 它的含义不是“开了一个一直存在的后台线程”，而是：
     *
     * CONTEXT_HOLDER 这个对象本身是全局唯一的
     * 但它保存的值不是一份共享值
     * 它会按“当前线程”分别存到每个线程自己的 ThreadLocalMap 里
     * 所以本质上更像这样：
     *
     * 线程 A 调 setContext(x)，值存在“线程 A 的口袋”里
     * 线程 B 调 getContext()，它只会去“线程 B 的口袋”里找
     * 如果线程 B 没放过值，就只能拿到 null
     */
    private static final ThreadLocal<MonitorContext> CONTEXT_HOLDER = new ThreadLocal<>();

    /**
     * 设置监控上下文
     */
    public static void setContext(MonitorContext context) {
        CONTEXT_HOLDER.set(context);
    }

    /**
     * 获取当前监控上下文
     */
    public static MonitorContext getContext() {
        return CONTEXT_HOLDER.get();
    }

    /**
     * 清除监控上下文
     */
    public static void clearContext() {
        CONTEXT_HOLDER.remove();
    }
}

