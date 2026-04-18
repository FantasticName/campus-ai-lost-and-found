package io.github.fantasticname.campusailostandfound.controller;

import io.github.fantasticname.campusailostandfound.annotation.RequireAuth;
import io.github.fantasticname.campusailostandfound.common.Result;
import io.github.fantasticname.campusailostandfound.constant.UserConstant;
import io.github.fantasticname.campusailostandfound.model.entity.Item;
import io.github.fantasticname.campusailostandfound.model.entity.Report;
import io.github.fantasticname.campusailostandfound.model.entity.User;
import io.github.fantasticname.campusailostandfound.model.vo.UserVO;
import io.github.fantasticname.campusailostandfound.service.ItemService;
import io.github.fantasticname.campusailostandfound.service.ReportService;
import io.github.fantasticname.campusailostandfound.service.StatisticsService;
import io.github.fantasticname.campusailostandfound.service.UserService;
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

    /**
     * 用户列表 (子查询延迟关联思想实现)
     */
    @GetMapping("/user/page")
    public Result<Page<UserVO>> listUsers(@RequestParam(defaultValue = "1") int current, 
                                          @RequestParam(defaultValue = "10") int size) {
        // 1. 先查出符合条件的 ID (子查询思想)
        LambdaQueryWrapper<User> idQuery = new LambdaQueryWrapper<>();
        idQuery.select(User::getId).orderByDesc(User::getCreateTime);
        Page<User> idPage = userService.page(new Page<>(current, size), idQuery);
        
        List<Long> ids = idPage.getRecords().stream().map(User::getId).collect(Collectors.toList());
        
        // 2. 根据 ID 查出完整信息 (延迟关联)
        Page<UserVO> resultPage = new Page<>(current, size, idPage.getTotal());
        if (ids.isEmpty()) {
            return Result.success(resultPage);
        }
        
        List<User> users = userService.listByIds(ids);
        List<UserVO> userVOs = users.stream().map(userService::getUserVO).collect(Collectors.toList());
        resultPage.setRecords(userVOs);
        
        return Result.success(resultPage);
    }

    @PostMapping("/user/ban")
    public Result<Boolean> banUser(@RequestParam Long userId, @RequestParam Integer status) {
        User user = new User();
        user.setId(userId);
        user.setStatus(status); // 详见 UserConstant
        return Result.success(userService.updateById(user));
    }

    /**
     * 失物招领信息列表 (子查询延迟关联思想实现)
     */
    @GetMapping("/item/page")
    public Result<Page<Item>> listItems(@RequestParam(defaultValue = "1") int current, 
                                        @RequestParam(defaultValue = "10") int size) {
        LambdaQueryWrapper<Item> idQuery = new LambdaQueryWrapper<>();
        idQuery.select(Item::getId).orderByDesc(Item::getCreateTime);
        Page<Item> idPage = itemService.page(new Page<>(current, size), idQuery);
        
        List<Long> ids = idPage.getRecords().stream().map(Item::getId).collect(Collectors.toList());
        
        Page<Item> resultPage = new Page<>(current, size, idPage.getTotal());
        if (!ids.isEmpty()) {
            resultPage.setRecords(itemService.listByIds(ids));
        }
        return Result.success(resultPage);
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
        LambdaQueryWrapper<Report> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.orderByDesc(Report::getCreateTime);
        return Result.success(reportService.page(new Page<>(current, size), queryWrapper));
    }

    @PostMapping("/report/audit")
    public Result<Boolean> auditReport(@RequestParam Long reportId, @RequestParam Integer status) {
        Report report = new Report();
        report.setId(reportId);
        report.setStatus(status); // 1-通过，2-驳回
        return Result.success(reportService.updateById(report));
    }

    /**
     * 平台统计数据
     */
    @GetMapping("/statistics")
    public Result<Map<String, Object>> getStatistics() {
        return Result.success(statisticsService.getOverview());
    }
}
