package io.github.fantasticname.campusailostandfound.context;

import io.github.fantasticname.campusailostandfound.model.entity.User;

/**
 * 用户上下文工具类
 * 
 * @author FantasticName
 */
public class UserContext {
    private static final ThreadLocal<User> USER_HOLDER = new ThreadLocal<>();

    public static void set(User user) {
        USER_HOLDER.set(user);
    }

    public static User get() {
        return USER_HOLDER.get();
    }

    public static Long getUserId() {
        User user = get();
        return user == null ? null : user.getId();
    }

    public static void clear() {
        USER_HOLDER.remove();
    }
}
