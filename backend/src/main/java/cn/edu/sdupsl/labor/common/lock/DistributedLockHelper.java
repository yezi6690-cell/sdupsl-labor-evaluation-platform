package cn.edu.sdupsl.labor.common.lock;

import cn.edu.sdupsl.labor.common.exception.BusinessException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * 轻量分布式锁辅助器：
 * 生产环境基于 Redis SET NX EX + Lua 原子解锁（锁粒度如 lock:event:signup:{eventId}）；
 * 测试环境（labor.lock.mode=local）平滑切换为进程内分桶锁，保障无外部 Redis 时测试可独立运行。
 */
@Component
public class DistributedLockHelper {

    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class
    );

    private final ObjectProvider<StringRedisTemplate> redisTemplateProvider;
    private final String lockMode;
    private final ConcurrentHashMap<String, ReentrantLock> localLocks = new ConcurrentHashMap<>();

    public DistributedLockHelper(
            ObjectProvider<StringRedisTemplate> redisTemplateProvider,
            @Value("${labor.lock.mode:redis}") String lockMode) {
        this.redisTemplateProvider = redisTemplateProvider;
        this.lockMode = lockMode;
    }

    public <T> T executeWithLock(String lockKey, long ttlSeconds, Supplier<T> action) {
        StringRedisTemplate redis = redisTemplateProvider.getIfAvailable();
        if ("local".equalsIgnoreCase(lockMode) || redis == null) {
            return runWithLocalLock(lockKey, action);
        }

        String token = UUID.randomUUID().toString();
        boolean acquired = false;
        long deadline = System.currentTimeMillis() + 3000L;
        while (System.currentTimeMillis() < deadline) {
            Boolean ok = redis.opsForValue().setIfAbsent(lockKey, token, Duration.ofSeconds(ttlSeconds));
            if (Boolean.TRUE.equals(ok)) {
                acquired = true;
                break;
            }
            try {
                Thread.sleep(40L);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                throw new BusinessException("系统繁忙，请稍后重试");
            }
        }
        if (!acquired) {
            throw new BusinessException("当前活动报名人数较多，请稍后再试");
        }
        try {
            return action.get();
        } finally {
            try {
                redis.execute(UNLOCK_SCRIPT, Collections.singletonList(lockKey), token);
            } catch (Exception ignored) {
            }
        }
    }

    private <T> T runWithLocalLock(String lockKey, Supplier<T> action) {
        ReentrantLock lock = localLocks.computeIfAbsent(lockKey, k -> new ReentrantLock());
        try {
            if (!lock.tryLock(3, TimeUnit.SECONDS)) {
                throw new BusinessException("当前活动报名人数较多，请稍后再试");
            }
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new BusinessException("系统繁忙，请稍后重试");
        }
        try {
            return action.get();
        } finally {
            lock.unlock();
        }
    }
}
