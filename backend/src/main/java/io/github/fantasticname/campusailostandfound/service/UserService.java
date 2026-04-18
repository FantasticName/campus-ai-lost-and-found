package io.github.fantasticname.campusailostandfound.service;

import com.baomidou.mybatisplus.extension.service.IService;
import io.github.fantasticname.campusailostandfound.model.entity.User;
import io.github.fantasticname.campusailostandfound.model.dto.UserRegisterDTO;
import io.github.fantasticname.campusailostandfound.model.dto.UserLoginDTO;
import io.github.fantasticname.campusailostandfound.model.dto.UserUpdateDTO;
import io.github.fantasticname.campusailostandfound.model.dto.UserPasswordUpdateDTO;
import io.github.fantasticname.campusailostandfound.model.vo.UserVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.multipart.MultipartFile;

/**
 * 用户服务接口
 * 
 * @author FantasticName
 */
public interface UserService extends IService<User> {

    /**
     * 用户注册
     *
     * @param userRegisterDTO 注册信息
     * @return 用户ID
     * @author FantasticName
     */
    long userRegister(UserRegisterDTO userRegisterDTO);

    /**
     * 用户登录
     *
     * @param userLoginDTO 登录信息
     * @return 用户视图
     * @author FantasticName
     */
    UserVO userLogin(UserLoginDTO userLoginDTO);

    /**
     * 更新个人信息
     *
     * @param userUpdateDTO 更新信息
     * @return 用户视图
     * @author FantasticName
     */
    UserVO updateProfile(UserUpdateDTO userUpdateDTO);

    /**
     * 上传头像并更新
     *
     * @param file   文件
     * @param userId 用户ID
     * @return 头像URL
     * @author FantasticName
     */
    String uploadAvatar(MultipartFile file, Long userId);

    /**
     * 修改密码
     *
     * @param userPasswordUpdateDTO 密码更新信息
     * @return 是否成功
     * @author FantasticName
     */
    boolean updatePassword(UserPasswordUpdateDTO userPasswordUpdateDTO);

    /**
     * 获取当前登录用户
     *
     * @param request 请求
     * @return 用户实体
     * @author FantasticName
     */
    User getLoginUser(HttpServletRequest request);

    /**
     * 获取脱敏后的用户信息
     *
     * @param user 用户实体
     * @return 用户视图
     * @author FantasticName
     */
    UserVO getUserVO(User user);
}
