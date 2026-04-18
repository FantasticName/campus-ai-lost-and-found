package io.github.fantasticname.campusailostandfound.controller;

import io.github.fantasticname.campusailostandfound.annotation.Idempotent;
import io.github.fantasticname.campusailostandfound.annotation.RequireAuth;
import io.github.fantasticname.campusailostandfound.common.Result;
import io.github.fantasticname.campusailostandfound.context.UserContext;
import io.github.fantasticname.campusailostandfound.model.entity.User;
import io.github.fantasticname.campusailostandfound.service.ReportService;
import io.github.fantasticname.campusailostandfound.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 举报控制器
 * 
 * @author FantasticName
 */
@RestController
@RequestMapping("/report")
public class ReportController {

    @Autowired
    private ReportService reportService;

    @Autowired
    private UserService userService;

    @PostMapping("/submit")
    @RequireAuth
    @Idempotent("report")
    public Result<Long> submit(@RequestParam Long itemId, 
                               @RequestParam String reason) {
        Long userId = UserContext.getUserId();
        long reportId = reportService.submitReport(itemId, userId, reason);
        return Result.success(reportId);
    }
}
