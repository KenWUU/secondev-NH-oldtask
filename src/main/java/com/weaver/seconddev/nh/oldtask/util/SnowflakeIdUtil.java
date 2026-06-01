package com.weaver.seconddev.nh.oldtask.util;

/**
 * 雪花算法ID生成工具类
 * 分布式唯一ID生成器，线程安全
 */
public class SnowflakeIdUtil {

    // ============================= 常量配置 =============================
    /** 起始时间戳 (2025-01-01 00:00:00)，可根据需求修改 */
    private static final long EPOCH = 1735689600000L;

    /** 机器ID所占位数 */
    private static final long WORKER_ID_BITS = 5L;
    /** 数据中心ID所占位数 */
    private static final long DATA_CENTER_ID_BITS = 5L;
    /** 序列号所占位数 */
    private static final long SEQUENCE_BITS = 12L;

    /** 最大机器ID (31) */
    private static final long MAX_WORKER_ID = ~(-1L << WORKER_ID_BITS);
    /** 最大数据中心ID (31) */
    private static final long MAX_DATA_CENTER_ID = ~(-1L << DATA_CENTER_ID_BITS);

    /** 机器ID左移位数 (12) */
    private static final long WORKER_ID_SHIFT = SEQUENCE_BITS;
    /** 数据中心ID左移位数 (12+5=17) */
    private static final long DATA_CENTER_ID_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS;
    /** 时间戳左移位数 (12+5+5=22) */
    private static final long TIMESTAMP_LEFT_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS + DATA_CENTER_ID_BITS;
    /** 序列号掩码 (4095) */
    private static final long SEQUENCE_MASK = ~(-1L << SEQUENCE_BITS);

    // ============================= 实例变量 =============================
    /** 工作机器ID (0-31) */
    private final long workerId;
    /** 数据中心ID (0-31) */
    private final long dataCenterId;
    /** 毫秒内序列号 (0-4095) */
    private long sequence = 0L;
    /** 上一次生成ID的时间戳 */
    private long lastTimestamp = -1L;

    // ============================= 单例模式 =============================
    private static volatile SnowflakeIdUtil instance;

    /**
     * 双检锁单例（推荐：手动指定机器ID和数据中心ID）
     * @param workerId 工作机器ID
     * @param dataCenterId 数据中心ID
     */
    public static SnowflakeIdUtil getInstance(long workerId, long dataCenterId) {
        if (instance == null) {
            synchronized (SnowflakeIdUtil.class) {
                if (instance == null) {
                    instance = new SnowflakeIdUtil(workerId, dataCenterId);
                }
            }
        }
        return instance;
    }

    /**
     * 默认单例（机器ID=0，数据中心ID=0，测试/单机环境使用）
     */
    public static SnowflakeIdUtil getInstance() {
        return getInstance(0, 0);
    }

    // ============================= 私有构造 =============================
    private SnowflakeIdUtil(long workerId, long dataCenterId) {
        // 校验ID合法性
        if (workerId > MAX_WORKER_ID || workerId < 0) {
            throw new IllegalArgumentException(String.format("机器ID不能大于%d且小于0", MAX_WORKER_ID));
        }
        if (dataCenterId > MAX_DATA_CENTER_ID || dataCenterId < 0) {
            throw new IllegalArgumentException(String.format("数据中心ID不能大于%d且小于0", MAX_DATA_CENTER_ID));
        }
        this.workerId = workerId;
        this.dataCenterId = dataCenterId;
    }

    // ============================= 核心方法 =============================
    /**
     * 生成下一个唯一ID（线程安全）
     * @return 唯一ID
     */
    public synchronized long nextId() {
        long currentTimestamp = getCurrentTimestamp();

        // 时钟回拨校验（关键：防止机器时间倒退导致ID重复）
        if (currentTimestamp < lastTimestamp) {
            throw new RuntimeException("时钟回拨，拒绝生成ID");
        }

        // 同一毫秒内，序列号自增
        if (currentTimestamp == lastTimestamp) {
            sequence = (sequence + 1) & SEQUENCE_MASK;
            // 序列号耗尽，等待下一毫秒
            if (sequence == 0) {
                currentTimestamp = waitNextMillis(lastTimestamp);
            }
        } else {
            // 不同毫秒，序列号重置为0
            sequence = 0L;
        }

        lastTimestamp = currentTimestamp;

        // 拼接ID：时间戳 | 数据中心ID | 机器ID | 序列号
        return ((currentTimestamp - EPOCH) << TIMESTAMP_LEFT_SHIFT)
                | (dataCenterId << DATA_CENTER_ID_SHIFT)
                | (workerId << WORKER_ID_SHIFT)
                | sequence;
    }

    /**
     * 等待下一毫秒
     */
    private long waitNextMillis(long lastTimestamp) {
        long timestamp = getCurrentTimestamp();
        while (timestamp <= lastTimestamp) {
            timestamp = getCurrentTimestamp();
        }
        return timestamp;
    }

    /**
     * 获取当前时间戳
     */
    private long getCurrentTimestamp() {
        return System.currentTimeMillis();
    }

    // ============================= 测试方法 =============================
    public static void main(String[] args) {
        // 单机测试：机器ID=1，数据中心ID=1
        SnowflakeIdUtil idUtil = SnowflakeIdUtil.getInstance(1, 1);
        // 生成10个ID
        for (int i = 0; i < 10; i++) {
            System.out.println("雪花ID：" + idUtil.nextId());
        }
    }
}