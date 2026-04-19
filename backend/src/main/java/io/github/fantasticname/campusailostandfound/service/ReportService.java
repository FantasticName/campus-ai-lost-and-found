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

    /**
     * 管理员分页查询举报 (子查询延迟关联)
     *
     * @param current 当前页
     * @param size    每页大小
     * @return 举报分页结果
     */
    com.baomidou.mybatisplus.extension.plugins.pagination.Page<Report> listReportsByPage(int current, int size);

    /**
     * 审核举报
     *
     * @param reportId 举报ID
     * @param status   状态 (1-通过, 2-驳回)
     * @return 是否成功
     */
    boolean auditReport(Long reportId, Integer status);
}
