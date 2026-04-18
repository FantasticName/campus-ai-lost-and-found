package io.github.fantasticname.campusailostandfound.common;

import lombok.Data;

import java.io.Serializable;

/**
 * 通用返回结果类.实现序列化接口，意味着这个类的对象可以被转换成字节流（用于网络传输、缓存到 Redis 等）
 * 
 * @param <T> 数据类型
 * @author FantasticName
 */
@Data
public class Result<T> implements Serializable {

    private int code;

    private T data;

    private String message;

    private String traceId;

    public Result(int code, T data, String message) {
        this.code = code;
        this.data = data;
        this.message = message;
    }

    public Result(int code, T data) {
        this(code, data, "");
    }

    public Result(ErrorCode errorCode) {
        this(errorCode.getCode(), null, errorCode.getMessage());
    }


    
    // 静态工厂方法如下


    /**
     * 成功
     *
     * @param data 数据
     * @param <T>  数据类型
     * @return Result
     */
    public static <T> Result<T> success(T data) {
        return new Result<>(0, data, "ok");
    }

    /**
     * 失败
     *
     * @param errorCode 错误码
     * @return Result
     */
    public static <T> Result<T> error(ErrorCode errorCode) {
        return new Result<>(errorCode);
    }

    /**
     * 失败
     *
     * @param code    状态码
     * @param message 错误信息
     * @return Result
     */
    public static <T> Result<T> error(int code, String message) {
        return new Result<>(code, null, message);
    }

    /**
     * 失败
     *
     * @param errorCode 错误码
     * @param message   错误信息
     * @return Result
     */
    public static <T> Result<T> error(ErrorCode errorCode, String message) {
        return new Result<>(errorCode.getCode(), null, message);
    }
}
