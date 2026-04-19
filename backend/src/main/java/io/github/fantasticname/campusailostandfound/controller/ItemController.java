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
import io.github.fantasticname.campusailostandfound.model.dto.ItemUpdateDTO;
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

    @GetMapping("/my")
    @RequireAuth
    public Result<List<ItemVO>> getMyItems() {
        Long userId = UserContext.getUserId();
        List<ItemVO> myItems = itemService.getMyItems(userId);
        return Result.success(myItems);
    }

    @PutMapping("/{id}")
    @RequireAuth
    public Result<Boolean> updateItem(@PathVariable Long id, @RequestBody ItemUpdateDTO itemUpdateDTO) {
        Long userId = UserContext.getUserId();
        boolean result = itemService.updateItem(id, itemUpdateDTO, userId);
        return Result.success(result);
    }

    @DeleteMapping("/{id}")
    @RequireAuth
    public Result<Boolean> deleteItem(@PathVariable Long id) {
        Long userId = UserContext.getUserId();
        boolean result = itemService.deleteItem(id, userId);
        return Result.success(result);
    }

    @GetMapping("/{id}")
    public Result<ItemVO> getDetail(@PathVariable Long id) {
        ItemVO itemVO = itemService.getItemVO(id);
        return Result.success(itemVO);
    }

    @PostMapping("/ai-describe/{id}")
    @RequireAuth
    @io.github.fantasticname.campusailostandfound.annotation.AiRateLimit
    public Result<String> generateAiDescription(@PathVariable Long id) {
        String description = itemService.generateAiDescription(id);
        return Result.success(description);
    }

    @PostMapping("/apply-top")
    @RequireAuth
    public Result<Boolean> applyTop(@RequestParam Long id, @RequestParam String reason) {
        Long userId = UserContext.getUserId();
        return Result.success(itemService.applyTop(id, userId, reason));
    }
}
