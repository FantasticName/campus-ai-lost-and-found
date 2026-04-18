package io.github.fantasticname.campusailostandfound.controller;

import io.github.fantasticname.campusailostandfound.annotation.RequireAuth;
import io.github.fantasticname.campusailostandfound.common.Result;
import io.github.fantasticname.campusailostandfound.context.UserContext;
import io.github.fantasticname.campusailostandfound.model.dto.ItemCreateDTO;
import io.github.fantasticname.campusailostandfound.model.dto.ItemQueryDTO;
import io.github.fantasticname.campusailostandfound.model.entity.User;
import io.github.fantasticname.campusailostandfound.model.vo.ItemVO;
import io.github.fantasticname.campusailostandfound.service.ItemService;
import io.github.fantasticname.campusailostandfound.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 失物招领信息控制器
 * 
 * @author FantasticName
 */
@RestController
@RequestMapping("/item")
public class ItemController {

    @Autowired
    private ItemService itemService;

    @Autowired
    private UserService userService;

    @PostMapping("/publish")
    @RequireAuth
    public Result<Long> publish(@RequestBody ItemCreateDTO itemCreateDTO) {
        Long userId = UserContext.getUserId();
        long itemId = itemService.publishItem(itemCreateDTO, userId);
        return Result.success(itemId);
    }

    @GetMapping("/feed")
    public Result<List<ItemVO>> getFeed(ItemQueryDTO queryDTO) {
        List<ItemVO> feed = itemService.queryFeed(queryDTO);
        return Result.success(feed);
    }

    @GetMapping("/{id}")
    public Result<ItemVO> getDetail(@PathVariable Long id) {
        ItemVO itemVO = itemService.getItemVO(id);
        return Result.success(itemVO);
    }
}
