package io.github.fantasticname.campusailostandfound.service;

import java.util.Map;

/**
 * 统计服务接口
 * 
 * @author FantasticName
 */
public interface StatisticsService {

    /**
     * 获取平台概览数据
     *
     * @return 统计数据Map
     * @author FantasticName
     */
    Map<String, Object> getOverview();

    /**
     * 记录用户活跃 (用于统计活跃用户)
     *
     * @param userId 用户ID
     * @author FantasticName
     */
    void recordUserActivity(Long userId);

    /**
     * 获取活跃用户数
     *
     * @param days 最近多少天
     * @return 活跃用户数量
     * @author FantasticName
     */
    long getActiveUserCount(int days);
}
