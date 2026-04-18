package io.github.fantasticname.campusailostandfound.controller;

import io.github.fantasticname.campusailostandfound.annotation.RequireAuth;
import io.github.fantasticname.campusailostandfound.common.Result;
import io.github.fantasticname.campusailostandfound.util.FileUtil;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 文件上传控制器
 * 
 * @author FantasticName
 */
@RestController
@RequestMapping("/file")
public class FileController {

    @PostMapping("/upload")
    @RequireAuth
    public Result<String> upload(@RequestParam("file") MultipartFile file) {
        String path = FileUtil.uploadFile(file);
        return Result.success(path);
    }
}
