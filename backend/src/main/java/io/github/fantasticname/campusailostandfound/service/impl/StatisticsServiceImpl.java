package io.github.fantasticname.campusailostandfound.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.github.fantasticname.campusailostandfound.model.entity.Item;
import io.github.fantasticname.campusailostandfound.service.ItemService;
import io.github.fantasticname.campusailostandfound.service.StatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.RedisStringCommands;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.extern.slf4j.Slf4j;
/**
 * 统计服务实现类
 * 
 * @author FantasticName
 */
@Service
@Slf4j
public class StatisticsServiceImpl implements StatisticsService {

    @Autowired
    private ItemService itemService;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private static final String USER_ACTIVITY_KEY = "user:activity:";

    /**
     * 获取平台概览数据
     *
     * @return 统计数据Map
     * @author FantasticName
     */
    @Override
    public Map<String, Object> getOverview() {
        log.info("获取系统概览统计开始");
        Map<String, Object> result = new HashMap<>();
        
        // 发布信息总数
        long totalCount = itemService.count();
        result.put("totalItems", totalCount);
        
        // 找回物品数量 (status = 1)
        long recoveredCount = itemService.count(new LambdaQueryWrapper<Item>().eq(Item::getStatus, 1));
        result.put("recoveredItems", recoveredCount);
        
        // 今日活跃用户 (Bitmap)
        long todayActiveUsers = getActiveUserCount(1);
        result.put("todayActiveUsers", todayActiveUsers);
        
        log.info("获取系统概览统计成功: totalItems={}, recoveredItems={}, todayActiveUsers={}", 
                totalCount, recoveredCount, todayActiveUsers);
        return result;
    }

    /**
     * 记录用户活跃
     *
     * @param userId 用户ID
     * @author FantasticName
     */
    @Override
    public void recordUserActivity(Long userId) {
        if (userId == null) return;
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String key = USER_ACTIVITY_KEY + today; //举例子 user:activity:20260419
        log.debug("记录用户活跃状态: userId={}, key={}", userId, key);
        // 使用 Bitmap 记录活跃用户
        redisTemplate.execute((RedisCallback<Object>) connection -> {
            // 【核心】利用 Redis 的 Bitmap（位图）
            connection.stringCommands().setBit(key.getBytes(), userId, true);
            return null;
        });
    }

    /**
     * 获取活跃用户数
     *
     * @param days 最近多少天
     * @return 活跃用户数量
     * @author FantasticName
     */
    @Override
    public long getActiveUserCount(int days) {
        log.info("查询活跃用户数开始: days={}", days);
        if (days <= 0) return 0;
        
        LocalDate today = LocalDate.now();
        // 拿到最近 N 天的 Key
        List<byte[]> keys = IntStream.range(0, days)
                .mapToObj(i -> (USER_ACTIVITY_KEY + today.minusDays(i).format(DateTimeFormatter.ofPattern("yyyyMMdd"))).getBytes())
                .collect(Collectors.toList());

        // // 【亮点】BitOp OR 运算：把多个 Bitmap 做“或”操作（只要有一天登录过就算活跃）
        long count = redisTemplate.execute((RedisCallback<Long>) connection -> {
            byte[] destKey = "user:activity:temp".getBytes();
            connection.stringCommands().bitOp(RedisStringCommands.BitOperation.OR, destKey, keys.toArray(new byte[0][0]));
            // 统计结果 Bitmap 中有多少个 1
            return connection.stringCommands().bitCount(destKey);
        });
        log.info("查询活跃用户数成功: days={}, count={}", days, count);
        return count;
    }
}
