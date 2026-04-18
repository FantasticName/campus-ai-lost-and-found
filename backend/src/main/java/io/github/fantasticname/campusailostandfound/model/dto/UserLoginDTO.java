package io.github.fantasticname.campusailostandfound.model.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 用户登录DTO
 * 
 * @author FantasticName
 */
@Data
public class UserLoginDTO implements Serializable {

    private String account; // 邮箱或手机号

    private String password;

    private static final long serialVersionUID = 1L;
}
