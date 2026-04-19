package io.github.fantasticname.campusailostandfound.controller;

import io.github.fantasticname.campusailostandfound.annotation.RequireAuth;
import io.github.fantasticname.campusailostandfound.common.Result;
import io.github.fantasticname.campusailostandfound.constant.UserConstant;
import io.github.fantasticname.campusailostandfound.model.entity.Item;
import io.github.fantasticname.campusailostandfound.model.entity.Report;
import io.github.fantasticname.campusailostandfound.model.entity.User;
import io.github.fantasticname.campusailostandfound.model.vo.UserVO;
import io.github.fantasticname.campusailostandfound.service.*;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 管理员控制器
 * 
 * @author FantasticName
 */
@RestController
@RequestMapping("/admin")
@RequireAuth("admin")
public class AdminController {

    @Autowired
    private UserService userService;

    @Autowired
    private ItemService itemService;

    @Autowired
    private ReportService reportService;

    @Autowired
    private StatisticsService statisticsService;

    @Autowired
    private CommentService commentService;

    /**
     * 用户列表 (子查询延迟关联思想实现)
     */
    @GetMapping("/user/page")
    public Result<Page<UserVO>> listUsers(@RequestParam(defaultValue = "1") int current, 
                                          @RequestParam(defaultValue = "10") int size) {
        return Result.success(userService.listUsersByPage(current, size));
    }

    @PostMapping("/user/ban")
    public Result<Boolean> banUser(@RequestParam Long userId, @RequestParam Integer status) {
        return Result.success(userService.banUser(userId, status));
    }

    /**
     * 失物招领信息列表 (子查询延迟关联思想实现)
     */
    @GetMapping("/item/page")
    public Result<Page<Item>> listItems(@RequestParam(defaultValue = "1") int current, 
                                        @RequestParam(defaultValue = "10") int size) {
        return Result.success(itemService.listItemsByPage(current, size));
    }

    @DeleteMapping("/item/{id}")
    public Result<Boolean> deleteItem(@PathVariable Long id) {
        return Result.success(itemService.removeById(id));
    }

    /**
     * 举报信息列表
     */
    @GetMapping("/report/page")
    public Result<Page<Report>> listReports(@RequestParam(defaultValue = "1") int current, 
                                            @RequestParam(defaultValue = "10") int size) {
        return Result.success(reportService.listReportsByPage(current, size));
    }

    @PostMapping("/report/audit")
    public Result<Boolean> auditReport(@RequestParam Long reportId, @RequestParam Integer status) {
        return Result.success(reportService.auditReport(reportId, status));
    }

    /**
     * 置顶申请列表
     */
    @GetMapping("/top/page")
    public Result<Page<Item>> listTopRequests(@RequestParam(defaultValue = "1") int current, 
                                              @RequestParam(defaultValue = "10") int size) {
        LambdaQueryWrapper<Item> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Item::getTopApplyStatus, 1).orderByDesc(Item::getCreateTime);
        return Result.success(itemService.page(new Page<>(current, size), queryWrapper));
    }

    /**
     * 审核置顶申请
     */
    @PostMapping("/top/audit")
    public Result<Boolean> auditTop(@RequestParam Long id, @RequestParam Integer status) {
        return Result.success(itemService.auditTop(id, status));
    }

    /**
     * 删除评论 (管理员)
     */
    @DeleteMapping("/comment/{id}")
    public Result<Boolean> deleteComment(@PathVariable Long id) {
        return Result.success(commentService.removeById(id));
    }

    /**
     * 获取待处理任务数量 (消息提醒)
     */
    @GetMapping("/todo/count")
    public Result<Map<String, Long>> getTodoCount() {
        long pendingReports = reportService.count(new LambdaQueryWrapper<Report>().eq(Report::getStatus, 0));
        long pendingTops = itemService.count(new LambdaQueryWrapper<Item>().eq(Item::getTopApplyStatus, 1));
        
        java.util.Map<String, Long> counts = new java.util.HashMap<>();
        counts.put("pendingReports", pendingReports);
        counts.put("pendingTops", pendingTops);
        return Result.success(counts);
    }

    /**
     * 获取用户详情 (管理员)
     */
    @GetMapping("/user/{id}")
    public Result<UserVO> getUserDetail(@PathVariable Long id) {
        User user = userService.getById(id);
        return Result.success(userService.getUserVO(user));
    }

    /**
     * 获取我封禁的用户列表
     */
    @GetMapping("/user/banned")
    public Result<Page<UserVO>> listBannedUsers(@RequestParam(defaultValue = "1") int current, 
                                                @RequestParam(defaultValue = "10") int size) {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getStatus, UserConstant.STATUS_BAN).orderByDesc(User::getUpdateTime);
        Page<User> userPage = userService.page(new Page<>(current, size), queryWrapper);
        
        Page<UserVO> resultPage = new Page<>(current, size, userPage.getTotal());
        resultPage.setRecords(userPage.getRecords().stream().map(userService::getUserVO).collect(Collectors.toList()));
        return Result.success(resultPage);
    }

    /**
     * 平台统计数据
     */
    @GetMapping("/statistics")
    public Result<Map<String, Object>> getStatistics() {
        return Result.success(statisticsService.getOverview());
    }
}
