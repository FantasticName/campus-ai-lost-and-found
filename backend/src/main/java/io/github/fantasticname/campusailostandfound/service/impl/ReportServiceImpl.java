package io.github.fantasticname.campusailostandfound.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.github.fantasticname.campusailostandfound.common.BusinessException;
import io.github.fantasticname.campusailostandfound.common.ErrorCode;
import io.github.fantasticname.campusailostandfound.mapper.ReportMapper;
import io.github.fantasticname.campusailostandfound.model.entity.Report;
import io.github.fantasticname.campusailostandfound.service.ReportService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
/**
 * 举报服务实现类
 * 
 * @author FantasticName
 */
@Service
@Slf4j
public class ReportServiceImpl extends ServiceImpl<ReportMapper, Report> implements ReportService {

    /**
     * 提交举报
     *
     * @param itemId 物品ID
     * @param userId 用户ID
     * @param reason 举报原因
     * @return 举报ID
     * @author FantasticName
     */
    @Override
    public long submitReport(Long itemId, Long userId, String reason) {
        log.info("提交举报开始: itemId={}, userId={}", itemId, userId);
        if (itemId == null || reason == null || reason.isEmpty()) {
            log.warn("提交举报失败: 物品ID或举报理由为空");
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "物品ID和举报理由不能为空");
        }

        Report report = new Report();
        report.setItemId(itemId);
        report.setUserId(userId);
        report.setReason(reason);
        report.setStatus(0);

        try {
            boolean saveResult = this.save(report);
            if (!saveResult) {
                log.error("提交举报失败: 数据库保存失败, itemId={}, userId={}", itemId, userId);
                throw new BusinessException(ErrorCode.OPERATION_ERROR);
            }
            log.info("提交举报成功: reportId={}, itemId={}", report.getId(), itemId);
            return report.getId();
        } catch (DuplicateKeyException e) {
            log.warn("提交举报失败: 用户重复举报, itemId={}, userId={}", itemId, userId);
            // 捕获唯一索引冲突
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "您已举报过该信息，请耐心等待管理员处理");
        }
    }

    @Override
    public com.baomidou.mybatisplus.extension.plugins.pagination.Page<Report> listReportsByPage(int current, int size) {
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Report> idQuery = new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        idQuery.select(Report::getId).orderByDesc(Report::getCreateTime);
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<Report> idPage = this.page(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(current, size), idQuery);
        
        java.util.List<Long> ids = idPage.getRecords().stream().map(Report::getId).collect(java.util.stream.Collectors.toList());
        
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<Report> resultPage = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(current, size, idPage.getTotal());
        if (!ids.isEmpty()) {
            resultPage.setRecords(this.listByIds(ids));
        }
        return resultPage;
    }

    @Override
    public boolean auditReport(Long reportId, Integer status) {
        Report report = new Report();
        report.setId(reportId);
        report.setStatus(status);
        return this.updateById(report);
    }
}
