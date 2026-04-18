package io.github.fantasticname.campusailostandfound.util;

import lombok.extern.slf4j.Slf4j;

import java.util.regex.Pattern;

/**
 * 正则校验工具类
 * 
 * @author FantasticName
 */
@Slf4j
public class RegexUtil {

    /**
     * 手机号正则 (1开头，11位数字)
     */
    public static final String PHONE_REGEX = "^1\\d{10}$";

    /**
     * 邮箱正则 (支持qq, 163, 126)
     */
    public static final String EMAIL_REGEX = "^[a-zA-Z0-9_-]+@(qq|163|126)\\.com$";

    /**
     * 密码正则 (6-12位长度)
     */
    public static final String PASSWORD_REGEX = "^.{6,12}$";

    /**
     * 用户名正则 (4-16位字母数字下划线)
     */
    public static final String USERNAME_REGEX = "^[a-zA-Z0-9_]{4,16}$";

    public static boolean validate(String regex, String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        boolean result = Pattern.matches(regex, text);
        if (!result) {
            log.debug("正则校验未通过: text={}, regex={}", text, regex);
        }
        return result;
    }
}
