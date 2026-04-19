package io.github.fantasticname.campusailostandfound.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.github.fantasticname.campusailostandfound.common.BusinessException;
import io.github.fantasticname.campusailostandfound.common.ErrorCode;
import io.github.fantasticname.campusailostandfound.constant.UserConstant;
import io.github.fantasticname.campusailostandfound.context.UserContext;
import io.github.fantasticname.campusailostandfound.mapper.UserMapper;
import io.github.fantasticname.campusailostandfound.model.dto.UserLoginDTO;
import io.github.fantasticname.campusailostandfound.model.dto.UserRegisterDTO;
import io.github.fantasticname.campusailostandfound.model.dto.UserUpdateDTO;
import io.github.fantasticname.campusailostandfound.model.dto.UserPasswordUpdateDTO;
import io.github.fantasticname.campusailostandfound.model.entity.User;
import io.github.fantasticname.campusailostandfound.model.vo.UserVO;
import io.github.fantasticname.campusailostandfound.service.UserService;
import io.github.fantasticname.campusailostandfound.util.FileUtil;
import io.github.fantasticname.campusailostandfound.util.JwtUtil;
import io.github.fantasticname.campusailostandfound.util.RegexUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户服务实现类
 * 
 * @author FantasticName
 */
@Service
@Slf4j
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    @org.springframework.beans.factory.annotation.Value("${ADMIN_INVITE_CODE:}")
    private String adminInviteCode;

    /**
     * 用户注册
     *
     * @param userRegisterDTO 注册信息
     * @return 用户ID
     * @author FantasticName
     */
    @Override
    public long userRegister(UserRegisterDTO userRegisterDTO) {
        String username = userRegisterDTO.getUsername();
        String email = userRegisterDTO.getEmail();
        String phone = userRegisterDTO.getPhone();
        String password = userRegisterDTO.getPassword();
        String checkPassword = userRegisterDTO.getCheckPassword();

        log.info("用户注册开始: username={}, email={}, phone={}", username, email, phone);

        // 1. 参数校验
        if (StringUtils.isAnyBlank(username, email, phone, password, checkPassword)) {
            log.warn("用户注册失败: 参数不能为空");
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数不能为空");
        }
        if (!password.equals(checkPassword)) {
            log.warn("用户注册失败: 两次输入的密码不一致, username={}", username);
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "两次输入的密码不一致");
        }

        // 2. 参数格式/长度校验
        if (username.length() < 4 || username.length() > 16) {
            log.warn("用户注册失败: 用户名长度不合法, username={}", username);
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户名长度必须在 4-16 位之间");
        }
        if (!RegexUtil.validate(RegexUtil.USERNAME_REGEX, username)) {
            log.warn("用户注册失败: 用户名格式不正确, username={}", username);
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户名格式不正确 (仅支持字母、数字和下划线)");
        }
        if (!RegexUtil.validate(RegexUtil.EMAIL_REGEX, email)) {
            log.warn("用户注册失败: 邮箱格式不正确, email={}", email);
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "邮箱格式不正确");
        }
        if (!RegexUtil.validate(RegexUtil.PHONE_REGEX, phone)) {
            log.warn("用户注册失败: 手机号格式不正确, phone={}", phone);
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "手机号格式不正确");
        }
        if (!RegexUtil.validate(RegexUtil.PASSWORD_REGEX, password)) {
            log.warn("用户注册失败: 密码格式不正确, username={}", username);
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码格式不正确 (6-12位)");
        }

        // 校验管理员邀请码
        if (UserConstant.ADMIN_ROLE.equals(userRegisterDTO.getRole())) {
            if (StringUtils.isBlank(adminInviteCode) || !adminInviteCode.equals(userRegisterDTO.getInviteCode())) {
                log.warn("用户注册失败: 管理员邀请码不正确, username={}", username);
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "管理员邀请码不正确");
            }
        }

        // 3. 检查是否已注册
        synchronized (username.intern()) {
            // 条件构造器，构造where 语句
            LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
            // 用lambda表达式, 类型安全, 避免字段名拼写错误
            queryWrapper.eq(User::getUsername, username)
                    .or().eq(User::getEmail, email);
            // 这里写成SQL语句是select count(*) from user where username = ? or email = ?
            // select count(*) 是不用回表查询的, 一切查询都在索引上 , 不用担心性能问题
            if (this.count(queryWrapper) > 0) {
                log.warn("用户注册失败: 用户名或邮箱已存在, username={}, email={}", username, email);
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户名或邮箱已存在");
            }

            // 4. 加密存储
            User user = new User();
            user.setUsername(username);
            user.setEmail(email);
            user.setPhone(phone);
            user.setPassword(passwordEncoder.encode(password));
            user.setNickname(username);
            if (StringUtils.isNotBlank(userRegisterDTO.getRole())) {
                user.setRole(userRegisterDTO.getRole());
            }
            
            // 用户信息写入数据库
            boolean saveResult = this.save(user);
            if (!saveResult) {
                log.error("用户注册失败: 数据库保存失败, username={}", username);
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "注册失败");
            }
            log.info("用户注册成功: userId={}, username={}", user.getId(), username);
            return user.getId();
        }
    }

    /**
     * 用户登录
     *
     * @param userLoginDTO 登录信息
     * @return 用户视图
     * @author FantasticName
     */
    @Override
    public UserVO userLogin(UserLoginDTO userLoginDTO) {
        String account = userLoginDTO.getAccount();
        String password = userLoginDTO.getPassword();

        log.info("用户登录开始: account={}", account);

        // 1. 参数校验
        if (StringUtils.isAnyBlank(account, password)) {
            log.warn("用户登录失败: 参数不能为空");
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数不能为空");
        }

        // 2. 查询用户 (邮箱或手机号)
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getEmail, account)
                .or().eq(User::getPhone, account);
        User user = this.getOne(queryWrapper);

        if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
            log.warn("用户登录失败: 账号或密码错误, account={}", account);
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号或密码错误");
        }

        // 3. 检查状态
        if (user.getStatus() != UserConstant.STATUS_NORMAL) {
            log.warn("用户登录失败: 账号已被封禁, userId={}, account={}", user.getId(), account);
            throw new BusinessException(ErrorCode.FORBIDDEN_ERROR, "该账号已被封禁");
        }

        // 4. 生成Token
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getId());
        claims.put("role", user.getRole());
        String token = jwtUtil.createToken(claims);

        log.info("用户登录成功: userId={}, account={}", user.getId(), account);

        // 5. 返回脱敏数据
        UserVO userVO = getUserVO(user);
        userVO.setToken(token);
        return userVO;
    }

    /**
     * 更新个人信息
     *
     * @param userUpdateDTO 更新信息
     * @return 用户视图
     * @author FantasticName
     */
    @Override
    @Caching(evict = {
            @CacheEvict(value = "itemDetail", allEntries = true),
            @CacheEvict(value = "itemFeed", allEntries = true)
    })
    public UserVO updateProfile(UserUpdateDTO userUpdateDTO) {
        User loginUser = UserContext.get();
        if (loginUser == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        log.info("更新用户信息开始: userId={}, updateDTO={}", loginUser.getId(), userUpdateDTO);

        String username = userUpdateDTO.getUsername();
        String nickname = userUpdateDTO.getNickname();
        String phone = userUpdateDTO.getPhone();
        String email = userUpdateDTO.getEmail();

        User user = new User();
        user.setId(loginUser.getId());

        if (StringUtils.isNotBlank(username)) {
            if (!username.equals(loginUser.getUsername())) {
                // 检查用户名是否被占用
                long count = this.count(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
                if (count > 0) {
                    log.warn("更新用户信息失败: 用户名已被占用, userId={}, username={}", loginUser.getId(), username);
                    throw new BusinessException(ErrorCode.PARAMS_ERROR, "该用户名已被占用");
                }
                user.setUsername(username);
            }
        }

        if (StringUtils.isNotBlank(email)) {
            if (!email.equals(loginUser.getEmail())) {
                // 检查邮箱是否被占用
                long count = this.count(new LambdaQueryWrapper<User>().eq(User::getEmail, email));
                if (count > 0) {
                    log.warn("更新用户信息失败: 邮箱已被占用, userId={}, email={}", loginUser.getId(), email);
                    throw new BusinessException(ErrorCode.PARAMS_ERROR, "该邮箱已被占用");
                }
                user.setEmail(email);
            }
        }

        if (StringUtils.isNotBlank(phone)) {
            user.setPhone(phone);
        }

        if (StringUtils.isNotBlank(nickname)) {
            user.setNickname(nickname);
        }

        boolean result = this.updateById(user);
        if (!result) {
            log.error("更新用户信息失败: 数据库更新失败, userId={}", loginUser.getId());
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "更新失败");
        }

        log.info("更新用户信息成功: userId={}", loginUser.getId());
        User updatedUser = this.getById(loginUser.getId());
        return getUserVO(updatedUser);
    }

    /**
     * 上传头像并更新数据库
     *
     * @param file   头像文件
     * @param userId 用户ID
     * @return 头像相对路径
     * @author FantasticName
     */
    @Override
    @Caching(evict = {
            @CacheEvict(value = "itemDetail", allEntries = true),
            @CacheEvict(value = "itemFeed", allEntries = true)
    })
    public String uploadAvatar(MultipartFile file, Long userId) {
        log.info("上传头像开始: userId={}", userId);
        String avatarUrl = FileUtil.uploadFile(file);
        
        User user = new User();
        user.setId(userId);
        user.setAvatar(avatarUrl);
        
        boolean result = this.updateById(user);
        if (!result) {
            log.error("上传头像更新数据库失败: userId={}", userId);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "头像更新失败");
        }
        
        log.info("上传头像成功: userId={}, url={}", userId, avatarUrl);
        return avatarUrl;
    }

    /**
     * 修改密码
     *
     * @param userPasswordUpdateDTO 密码更新信息
     * @return 是否成功
     * @author FantasticName
     */
    @Override
    public boolean updatePassword(UserPasswordUpdateDTO userPasswordUpdateDTO) {
        User loginUser = UserContext.get();
        if (loginUser == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        log.info("修改密码开始: userId={}", loginUser.getId());

        String oldPassword = userPasswordUpdateDTO.getOldPassword();
        String newPassword = userPasswordUpdateDTO.getNewPassword();
        String checkPassword = userPasswordUpdateDTO.getCheckPassword();

        // 1. 参数校验
        if (StringUtils.isAnyBlank(oldPassword, newPassword, checkPassword)) {
            log.warn("修改密码失败: 参数不能为空, userId={}", loginUser.getId());
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数不能为空");
        }
        if (!newPassword.equals(checkPassword)) {
            log.warn("修改密码失败: 两次输入的密码不一致, userId={}", loginUser.getId());
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "两次输入的密码不一致");
        }

        // 2. 验证原密码
        if (!passwordEncoder.matches(oldPassword, loginUser.getPassword())) {
            log.warn("修改密码失败: 原密码错误, userId={}", loginUser.getId());
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "原密码错误");
        }

        // 3. 校验新密码格式
        if (!RegexUtil.validate(RegexUtil.PASSWORD_REGEX, newPassword)) {
            log.warn("修改密码失败: 新密码格式不正确, userId={}", loginUser.getId());
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "新密码格式不正确 (6-12位)");
        }

        // 4. 更新密码
        User user = new User();
        user.setId(loginUser.getId());
        user.setPassword(passwordEncoder.encode(newPassword));
        
        boolean result = this.updateById(user);
        if (result) {
            log.info("修改密码成功: userId={}", loginUser.getId());
        } else {
            log.error("修改密码失败: 数据库更新失败, userId={}", loginUser.getId());
        }
        return result;
    }

    /**
     * 获取当前登录用户
     *
     * @param request HTTP请求
     * @return 用户实体
     * @author FantasticName
     */
    @Override
    public User getLoginUser(HttpServletRequest request) {
        // 如果上下文已经有用户，直接返回 (优化)
        User contextUser = UserContext.get();
        if (contextUser != null) {
            return contextUser;
        }
        
        String token = request.getHeader("Authorization");
        if (StringUtils.isBlank(token)) {
            log.debug("获取当前登录用户失败: Token 为空");
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        try {
            Map<String, Object> claims = jwtUtil.parseToken(token);
            Long userId = Long.valueOf(claims.get("userId").toString());
            User user = this.getById(userId);
            if (user == null) {
                log.warn("获取当前登录用户失败: 用户不存在, userId={}", userId);
                throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
            }
            log.debug("获取当前登录用户成功: userId={}", userId);
            return user;
        } catch (Exception e) {
            log.error("解析 Token 失败: {}", e.getMessage());
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
    }

    /**
     * 获取用户脱敏视图对象
     *
     * @param user 用户实体
     * @return 用户视图
     * @author FantasticName
     */
    @Override
    public UserVO getUserVO(User user) {
        if (user == null) {
            return null;
        }
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        return userVO;
    }

    @Override
    public com.baomidou.mybatisplus.extension.plugins.pagination.Page<UserVO> listUsersByPage(int current, int size) {
        // 1. 先查出符合条件的 ID (子查询思想)
        LambdaQueryWrapper<User> idQuery = new LambdaQueryWrapper<>();
        idQuery.select(User::getId).orderByDesc(User::getCreateTime);
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<User> idPage = this.page(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(current, size), idQuery);
        
        java.util.List<Long> ids = idPage.getRecords().stream().map(User::getId).collect(java.util.stream.Collectors.toList());
        
        // 2. 根据 ID 查出完整信息 (延迟关联)
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<UserVO> resultPage = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(current, size, idPage.getTotal());
        if (ids.isEmpty()) {
            return resultPage;
        }
        
        java.util.List<User> users = this.listByIds(ids);
        java.util.List<UserVO> userVOs = users.stream().map(this::getUserVO).collect(java.util.stream.Collectors.toList());
        resultPage.setRecords(userVOs);
        
        return resultPage;
    }

    @Override
    public boolean banUser(Long userId, Integer status) {
        User user = new User();
        user.setId(userId);
        user.setStatus(status);
        return this.updateById(user);
    }
}
