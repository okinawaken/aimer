package cn.nicomoe.aimer.util;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.spring.SpringUtil;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.redisson.api.RBatch;
import org.redisson.api.RBucket;
import org.redisson.api.RList;
import org.redisson.api.RListAsync;
import org.redisson.api.RMap;
import org.redisson.api.RRateLimiter;
import org.redisson.api.RScoredSortedSet;
import org.redisson.api.RTopic;
import org.redisson.api.RateType;
import org.redisson.api.RedissonClient;
import org.redisson.api.options.KeysScanOptions;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Redis 缓存工具。 <p>按 Redis 数据结构拆分为静态内部类，调用方式如 {@code RedisCacheUtils.Strings.set(...)}。</p>
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RedisCacheUtils {

    private static final RedissonClient CLIENT = SpringUtil.getBean(RedissonClient.class);

    /**
     * 键操作：删除、过期、存在性与扫描。
     */
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Keys {

        /**
         * 删除指定 key。
         */
        public static boolean delete(String key) {
            return CLIENT.getBucket(key).delete();
        }

        /**
         * 按通配符模式批量删除 key，例如 {@code user:*}。
         */
        public static void deleteByPattern(String pattern) {
            CLIENT.getKeys().deleteByPattern(pattern);
        }

        /**
         * 设置 key 的过期时间。
         */
        public static boolean expire(String key, Duration duration) {
            return CLIENT.getBucket(key).expire(duration);
        }

        /**
         * 获取 key 的剩余存活时间。
         */
        public static long getTimeToLive(String key) {
            return CLIENT.getBucket(key).remainTimeToLive();
        }

        /**
         * 判断 key 是否存在。
         */
        public static boolean exists(String key) {
            return CLIENT.getKeys().countExists(key) > 0;
        }

        /**
         * 按通配符模式扫描 key（基于 {@code SCAN} 游标，不会阻塞 Redis）。
         */
        public static Collection<String> scan(String pattern) {
            KeysScanOptions options = KeysScanOptions.defaults();
            options.pattern(pattern);
            return CLIENT.getKeys().getKeysStream(options).toList();
        }
    }

    /**
     * String：对象缓存与原子计数。
     */
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Strings {

        /**
         * 设置缓存值（无过期时间）。
         */
        public static <T> void set(String key, T value) {
            CLIENT.getBucket(key).set(value);
        }

        /**
         * 设置缓存值并指定过期时间。
         */
        public static <T> void set(String key, T value, Duration duration) {
            CLIENT.getBucket(key).set(value, duration);
        }

        /**
         * 仅当 key 不存在时设置缓存值（等价于 {@code SETNX}）。
         */
        public static <T> boolean setIfAbsent(String key, T value) {
            return CLIENT.getBucket(key).setIfAbsent(value);
        }

        /**
         * 仅当 key 不存在时设置缓存值，并指定过期时间。
         */
        public static <T> boolean setIfAbsent(String key, T value, Duration duration) {
            return CLIENT.getBucket(key).setIfAbsent(value, duration);
        }

        /**
         * 仅当 key 已存在时覆盖缓存值（等价于 {@code SET XX}）。
         */
        public static <T> boolean setIfExists(String key, T value) {
            return CLIENT.getBucket(key).setIfExists(value);
        }

        /**
         * 仅当 key 已存在时覆盖缓存值，并指定过期时间。
         */
        public static <T> boolean setIfExists(String key, T value, Duration duration) {
            return CLIENT.getBucket(key).setIfExists(value, duration);
        }

        /**
         * 获取缓存值。
         */
        public static <T> T get(String key) {
            RBucket<T> bucket = CLIENT.getBucket(key);
            return bucket.get();
        }

        /**
         * 获取缓存值，key 不存在时返回默认值。
         */
        public static <T> T getOrDefault(String key, T defaultValue) {
            return ObjectUtil.defaultIfNull(Strings.<T>get(key), defaultValue);
        }

        /**
         * 原子自增 1。
         */
        public static long incr(String key) {
            return CLIENT.getAtomicLong(key).incrementAndGet();
        }

        /**
         * 原子自减 1。
         */
        public static long decr(String key) {
            return CLIENT.getAtomicLong(key).decrementAndGet();
        }
    }

    /**
     * List：列表。
     */
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Lists {

        /**
         * 向列表尾部批量追加元素（无过期时间）。
         */
        public static <T> void addAll(String key, List<T> value) {
            RList<T> list = CLIENT.getList(key);
            list.addAll(value);
        }

        /**
         * 向列表尾部批量追加元素并设置过期时间（通过 Batch 一次提交）。
         */
        public static <T> void addAll(String key, List<T> value, Duration duration) {
            RBatch batch = CLIENT.createBatch();
            RListAsync<T> list = batch.getList(key);
            list.addAllAsync(value);
            list.expireAsync(duration);
            batch.execute();
        }

        /**
         * 读取列表全部元素。
         */
        public static <T> List<T> readAll(String key) {
            RList<T> list = CLIENT.getList(key);
            return list.readAll();
        }
    }

    /**
     * Hash：哈希表。
     */
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Hashes {

        /**
         * 设置哈希字段值。
         */
        public static <T> void put(String key, String field, T value) {
            RMap<String, T> map = CLIENT.getMap(key);
            map.put(field, value);
        }

        /**
         * 获取哈希字段值。
         */
        public static <T> T get(String key, String field) {
            RMap<String, T> map = CLIENT.getMap(key);
            return map.get(field);
        }

        /**
         * 读取整个哈希表。
         */
        public static <T> Map<String, T> readAll(String key) {
            RMap<String, T> map = CLIENT.getMap(key);
            return map.readAllMap();
        }

        /**
         * 判断哈希中是否存在指定字段。
         */
        public static boolean containsKey(String key, String field) {
            RMap<String, ?> map = CLIENT.getMap(key);
            return map.containsKey(field);
        }

        /**
         * 批量删除哈希字段。
         */
        public static long remove(String key, String... fields) {
            RMap<String, ?> map = CLIENT.getMap(key);
            return map.fastRemove(fields);
        }
    }

    /**
     * Sorted Set：有序集合。
     */
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class ZSets {

        /**
         * 添加元素并设置分值；元素已存在时仅更新分值。
         */
        public static <T> boolean add(String key, T value, double score) {
            RScoredSortedSet<T> zSet = CLIENT.getScoredSortedSet(key);
            return zSet.add(score, value);
        }

        /**
         * 获取元素分值。
         */
        public static <T> Double getScore(String key, T value) {
            RScoredSortedSet<T> zSet = CLIENT.getScoredSortedSet(key);
            return zSet.getScore(value);
        }

        /**
         * 获取元素排名（按分值升序，从 0 开始）。
         */
        public static <T> Integer getRank(String key, T value) {
            RScoredSortedSet<T> zSet = CLIENT.getScoredSortedSet(key);
            return zSet.rank(value);
        }

        /**
         * 获取集合元素数量。
         */
        public static int size(String key) {
            RScoredSortedSet<Object> zSet = CLIENT.getScoredSortedSet(key);
            return zSet.size();
        }

        /**
         * 删除指定元素。
         */
        public static <T> boolean remove(String key, T value) {
            RScoredSortedSet<T> zSet = CLIENT.getScoredSortedSet(key);
            return zSet.remove(value);
        }

        /**
         * 删除分值在 {@code [min, max]} 闭区间内的所有元素。
         */
        public static int removeRangeByScore(String key, double min, double max) {
            RScoredSortedSet<Object> zSet = CLIENT.getScoredSortedSet(key);
            return zSet.removeRangeByScore(min, true, max, true);
        }

        /**
         * 删除排名在 {@code [startIndex, endIndex]} 闭区间内的元素。
         */
        public static int removeRangeByRank(String key, int startIndex, int endIndex) {
            RScoredSortedSet<Object> zSet = CLIENT.getScoredSortedSet(key);
            return zSet.removeRangeByRank(startIndex, endIndex);
        }

        /**
         * 读取分值在 {@code [min, max]} 闭区间内的元素。
         */
        public static <T> Collection<T> readByScore(String key, double min, double max) {
            RScoredSortedSet<T> zSet = CLIENT.getScoredSortedSet(key);
            return zSet.valueRange(min, true, max, true);
        }

        /**
         * 分页读取分值在 {@code [min, max]} 闭区间内的元素。
         */
        public static <T> Collection<T> readByScore(String key, double min, double max, int offset, int count) {
            RScoredSortedSet<T> zSet = CLIENT.getScoredSortedSet(key);
            return zSet.valueRange(min, true, max, true, offset, count);
        }

        /**
         * 统计分值在 {@code [min, max]} 闭区间内的元素数量。
         */
        public static int countByScore(String key, double min, double max) {
            RScoredSortedSet<Object> zSet = CLIENT.getScoredSortedSet(key);
            return zSet.count(min, true, max, true);
        }

        /**
         * 累加指定元素的分值总和，不存在的元素会被跳过。
         */
        public static <T> double sumScore(String key, Collection<T> values) {
            RScoredSortedSet<T> zSet = CLIENT.getScoredSortedSet(key);
            double sum = 0;
            for (T value : values) {
                Double score = zSet.getScore(value);
                if (Objects.nonNull(score)) {
                    sum += score;
                }
            }
            return sum;
        }
    }

    /**
     * Pub/Sub：发布订阅。
     */
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class PubSub {

        /**
         * 发布消息，并在当前进程内同步消费一次。
         */
        public static <T> void publish(String name, T msg, Consumer<T> consumer) {
            RTopic topic = CLIENT.getTopic(name);
            topic.publish(msg);
            consumer.accept(msg);
        }

        /**
         * 发布消息。
         */
        public static <T> void publish(String name, T msg) {
            RTopic topic = CLIENT.getTopic(name);
            topic.publish(msg);
        }

        /**
         * 订阅频道消息，消息到达时回调消费者。
         */
        public static <T> void subscribe(String name, Class<T> clazz, Consumer<T> consumer) {
            RTopic topic = CLIENT.getTopic(name);
            topic.addListener(clazz, (channel, msg) -> consumer.accept(msg));
        }
    }

    /**
     * Redis 模块：令牌桶限流。
     */
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class RateLimiters {

        /**
         * 尝试获取 1 个令牌，限流间隔以秒为单位。
         */
        public static boolean tryAcquire(String key, RateType rateType, int rate, int rateInterval) {
            return tryAcquire(key, rateType, rate, Duration.ofSeconds(rateInterval));
        }

        /**
         * 尝试获取 1 个令牌；首次调用时初始化限流规则，规则已存在则不覆盖。
         */
        public static boolean tryAcquire(String key, RateType rateType, int rate, Duration rateInterval) {
            RRateLimiter rateLimiter = CLIENT.getRateLimiter(key);
            rateLimiter.trySetRate(rateType, rate, rateInterval);
            return rateLimiter.tryAcquire(1);
        }
    }
}
