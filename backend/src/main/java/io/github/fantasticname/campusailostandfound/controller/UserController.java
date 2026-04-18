package io.github.fantasticname.campusailostandfound.controller;

import io.github.fantasticname.campusailostandfound.annotation.RequireAuth;
import io.github.fantasticname.campusailostandfound.common.Result;
import io.github.fantasticname.campusailostandfound.context.UserContext;
import io.github.fantasticname.campusailostandfound.model.dto.UserLoginDTO;
import io.github.fantasticname.campusailostandfound.model.dto.UserRegisterDTO;
import io.github.fantasticname.campusailostandfound.model.dto.UserUpdateDTO;
import io.github.fantasticname.campusailostandfound.model.dto.UserPasswordUpdateDTO;
import io.github.fantasticname.campusailostandfound.model.entity.User;
import io.github.fantasticname.campusailostandfound.model.vo.UserVO;
import io.github.fantasticname.campusailostandfound.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 用户控制器
 * 
 * @author FantasticName
 */
@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserService userService;

    @PostMapping("/register")
    public Result<Long> register(@Valid @RequestBody UserRegisterDTO userRegisterDTO) {
        long userId = userService.userRegister(userRegisterDTO);
        return Result.success(userId);
    }

    @PostMapping("/login")
    public Result<UserVO> login(@RequestBody UserLoginDTO userLoginDTO) {
        UserVO userVO = userService.userLogin(userLoginDTO);
        return Result.success(userVO);
    }

    @GetMapping("/current")
    @RequireAuth
    public Result<UserVO> getCurrentUser() {
        UserVO userVO = userService.getUserVO(UserContext.get());
        return Result.success(userVO);
    }

    @PostMapping("/update")
    @RequireAuth
    public Result<UserVO> updateProfile(@Valid @RequestBody UserUpdateDTO userUpdateDTO) {
        UserVO userVO = userService.updateProfile(userUpdateDTO);
        return Result.success(userVO);
    }

    @PostMapping("/avatar")
    @RequireAuth
    public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file) {
        Long userId = UserContext.getUserId();
        String avatarUrl = userService.uploadAvatar(file, userId);
        return Result.success(avatarUrl);
    }

    @PostMapping("/password/update")
    @RequireAuth
    public Result<Boolean> updatePassword(@Valid @RequestBody UserPasswordUpdateDTO passwordUpdateDTO) {
        boolean result = userService.updatePassword(passwordUpdateDTO);
        return Result.success(result);
    }
}
