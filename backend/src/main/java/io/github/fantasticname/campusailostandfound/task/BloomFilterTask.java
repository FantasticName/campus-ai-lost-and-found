package io.github.fantasticname.campusailostandfound.task;

import io.github.fantasticname.campusailostandfound.service.impl.ItemServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 缓存预热与布隆过滤器定时重建任务
 * 
 * @author FantasticName
 */
@Component
@Slf4j
public class BloomFilterTask {

    @Autowired
    private ItemServiceImpl itemService;

    /**
     * 每天凌晨3点重建布隆过滤器
     * 确保过滤器的有效性并清理已软删除的ID
     */
    @Scheduled(cron = "0 0 3 * * ?")
    public void rebuildBloomFilter() {
        log.info("开始执行定时任务：重建物品ID布隆过滤器");
        try {
            itemService.rebuildBloomFilter();
            log.info("定时任务执行成功：布隆过滤器已重建");
        } catch (Exception e) {
            log.error("定时任务执行失败：重建布隆过滤器异常", e);
        }
    }
}
