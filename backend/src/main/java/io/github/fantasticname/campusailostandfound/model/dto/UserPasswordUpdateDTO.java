package io.github.fantasticname.campusailostandfound.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 用户密码更新请求
 * 
 * @author FantasticName
 */
@Data
public class UserPasswordUpdateDTO implements Serializable {

    @NotBlank(message = "旧密码不能为空")
    private String oldPassword;

    @NotBlank(message = "新密码不能为空")
    @Size(min = 6, max = 12, message = "新密码长度必须在 6-12 位之间")
    private String newPassword;

    @NotBlank(message = "确认密码不能为空")
    private String checkPassword;

    private static final long serialVersionUID = 1L;
}
