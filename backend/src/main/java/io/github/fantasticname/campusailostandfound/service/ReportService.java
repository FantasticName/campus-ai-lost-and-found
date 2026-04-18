package io.github.fantasticname.campusailostandfound.service;

import com.baomidou.mybatisplus.extension.service.IService;
import io.github.fantasticname.campusailostandfound.model.entity.Report;

/**
 * 举报服务接口
 * 
 * @author FantasticName
 */
public interface ReportService extends IService<Report> {

    /**
     * 提交举报
     *
     * @param itemId 物品ID
     * @param userId 用户ID
     * @param reason 举报原因
     * @return 举报ID
     * @author FantasticName
     */
    long submitReport(Long itemId, Long userId, String reason);
}
