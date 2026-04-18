package io.github.fantasticname.campusailostandfound.model.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 用户更新请求
 * 
 * @author FantasticName
 */
@Data
public class UserUpdateDTO implements Serializable {

    @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "用户名仅支持字母、数字和下划线")
    @Size(min = 4, max = 16, message = "用户名长度必须在 4-16 位之间")
    private String username;

    @Size(min = 2, max = 20, message = "昵称长度必须在 2-20 位之间")
    private String nickname;

    // private String avatar;

    @Pattern(regexp = "^1\\d{10}$", message = "手机号格式不正确")
    private String phone;

    @Pattern(regexp = "^[a-zA-Z0-9_-]+@(qq|163|126)\\.com$", message = "邮箱格式不正确")
    private String email;

    private static final long serialVersionUID = 1L;
}
