package io.github.fantasticname.campusailostandfound.controller;

import io.github.fantasticname.campusailostandfound.annotation.RequireAuth;
import io.github.fantasticname.campusailostandfound.common.Result;
import io.github.fantasticname.campusailostandfound.context.UserContext;
import io.github.fantasticname.campusailostandfound.model.entity.User;
import io.github.fantasticname.campusailostandfound.model.vo.CommentVO;
import io.github.fantasticname.campusailostandfound.service.CommentService;
import io.github.fantasticname.campusailostandfound.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 评论控制器
 * 
 * @author FantasticName
 */
@RestController
@RequestMapping("/comment")
public class CommentController {

    @Autowired
    private CommentService commentService;

    @Autowired
    private UserService userService;

    @PostMapping("/publish")
    @RequireAuth
    public Result<Long> publish(@RequestParam Long itemId, 
                                @RequestParam String content, 
                                @RequestParam(required = false) Long parentId) {
        Long userId = UserContext.getUserId();
        long commentId = commentService.publishComment(itemId, userId, content, parentId);
        return Result.success(commentId);
    }

    @GetMapping("/list/{itemId}")
    @RequireAuth
    public Result<List<CommentVO>> listByItem(@PathVariable Long itemId) {
        List<CommentVO> comments = commentService.listCommentsByItemId(itemId);
        return Result.success(comments);
    }
}
