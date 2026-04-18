package io.github.fantasticname.campusailostandfound.util;

import io.github.fantasticname.campusailostandfound.common.BusinessException;
import io.github.fantasticname.campusailostandfound.common.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * 文件工具类
 * 提供文件上传和删除的功能
 * 主要用于用户头像等图片文件的管理
 * 
 * @author FantasticName
 */
@Slf4j
public class FileUtil {

    /**
     * 文件上传的根目录
     * 该路径相对于项目运行时的根目录
     *
     */
    private static final String UPLOAD_DIR = System.getProperty("user.dir") + File.separator + "uploads" + File.separator;

    public static String getUploadDir() {
        return UPLOAD_DIR;
    }

    /**
     * Nginx 访问前缀
     */
    private static final String URL_PREFIX = "/upload/";

    /**
     * 允许上传的文件后缀名白名单
     * 只有在此集合中的后缀名才允许上传
     * 防止用户上传可执行文件、脚本文件等危险文件类型
     */
    private static final Set<String> ALLOWED_EXTENSIONS = new HashSet<>(Arrays.asList(
            ".jpg", ".jpeg", ".png", ".gif", ".webp"
    ));

    /**
     * 上传文件到服务器本地
     * 该方法会进行文件校验、重命名、目录创建和文件保存等操作
     *
     * @param file 前端传递过来的 MultipartFile 文件对象，封装了文件内容、原始文件名等信息
     * @return 文件保存后的相对路径，例如 "uploads/a1b2c3d4-e5f6-7890-abcd-ef1234567890.png"
     *         该路径可以直接存储到数据库中供后续访问使用
     * @throws BusinessException 当文件为空、文件类型不支持或保存失败时抛出业务异常
     */
    public static String uploadFile(MultipartFile file) {
        // 校验文件是否为空，防止前端未选择文件或传递空数据
        if (file == null || file.isEmpty()) {
            
            log.warn("文件上传失败: 文件为空");
            
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件不能为空");
        }

        // 获取用户上传时的原始文件名，例如 "我的头像.PNG"
        String originalFilename = file.getOriginalFilename();
        // 从原始文件名中提取文件后缀名
        // 条件判断：原始文件名不为空且包含点号，否则后缀名设置为空字符串
        String suffix = originalFilename != null && originalFilename.contains(".") 
                // 取最后一个点号之后的部分，并转换为小写，例如 ".png"
                ? originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase() 
                : "";

        // 白名单校验：检查后缀名是否在允许的集合中
        if (!ALLOWED_EXTENSIONS.contains(suffix)) {
            // 记录日志，包括原始文件名和提取的后缀名，便于安全审计
            log.warn("文件上传失败: 不支持的文件类型, originalFilename={}, suffix={}", originalFilename, suffix);
            // 抛出业务异常，阻止非图片文件的上传
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "不支持的文件类型，仅允许上传图片 (jpg, jpeg, png, gif, webp)");
        }

        // 生成全局唯一的文件名
        // 使用 UUID 替换原始文件名，避免以下问题：
        // 1. 文件名冲突：多个用户上传同名文件会相互覆盖
        // 2. 路径穿越攻击：恶意文件名如 "../../../etc/passwd"
        // 3. 特殊字符问题：中文、空格等可能导致文件系统异常
        String filename = UUID.randomUUID().toString() + suffix;

        // 记录开始上传日志，包含原始文件名和目标文件名，便于追踪
        log.info("开始上传文件: originalFilename={}, targetFilename={}", originalFilename, filename);

        // 创建上传目录的 File 对象
        File dir = new File(UPLOAD_DIR);
        log.info("上传目录绝对路径: {}", dir.getAbsolutePath());  // 添加这行，记录上传目录的绝对路径
        // 检查目录是否存在
        if (!dir.exists()) {
            // 如果目录不存在，则递归创建所有缺失的父目录
            log.info("创建上传目录: {}", UPLOAD_DIR);
            dir.mkdirs();
        }

        // 构建目标文件对象，指向目录下的新文件
        File dest = new File(dir, filename);
        try {
            // 将 MultipartFile 中的文件内容写入目标文件
            // transferTo 方法是 Spring 提供的，会将上传的临时文件移动到指定位置
            file.transferTo(dest);
        } catch (IOException e) {
            // 文件写入失败，可能是磁盘空间不足、权限不足等系统级错误
            log.error("文件保存到本地失败: {}", e.getMessage());
            // 抛出系统异常，避免将底层异常细节暴露给前端
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "文件上传失败");
        }

        // 构建文件的相对访问路径
        // 该路径将会存储到数据库中，例如 user 表的 avatar 字段
        String relativePath = URL_PREFIX + filename;
        // 记录上传成功日志
        log.info("文件上传成功: absPath={}, webPath={}", dest.getAbsolutePath(), relativePath);
        // 将相对路径返回给调用方
        return relativePath;
    }

    /**
     * 根据相对路径删除服务器上的文件
     * 该方法通常用于更换头像时删除旧头像文件，以释放磁盘空间
     *
     * @param path 文件的相对路径，例如 "/upload/a1b2c3d4-e5f6-7890-abcd-ef1234567890.png"
     */
    public static void deleteFile(String path) {
        // 记录删除操作日志
        log.info("删除文件: webPath={}", path);
        
        if (path == null || !path.startsWith(URL_PREFIX)) {
            log.warn("删除文件失败: 非法路径, path={}", path);
            return;
        }

        // 提取文件名
        String filename = path.substring(URL_PREFIX.length());
        // 根据路径创建 File 对象
        File file = new File(UPLOAD_DIR, filename);
        // 检查文件是否真实存在
        if (file.exists()) {
            // 执行删除操作
            boolean deleted = file.delete();
            // 根据删除结果记录不同日志级别
            if (deleted) {
                log.info("文件删除成功: path={}", path);
            } else {
                // 删除失败通常是因为文件被其他进程占用或权限问题
                log.warn("文件删除失败: path={}", path);
            }
        } else {
            // 文件不存在时仅记录警告，不抛出异常，保证业务主流程不受影响
            log.warn("要删除的文件不存在: path={}", path);
        }
    }
}