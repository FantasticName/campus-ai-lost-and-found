package io.github.fantasticname.campusailostandfound.context;

/**
 * TraceId上下文，用于存储当前请求的TraceId
 * 
 * @author FantasticName
 */
public class TraceIdContext {

    private static final ThreadLocal<String> TRACE_ID = new ThreadLocal<>();

    public static void set(String traceId) {
        TRACE_ID.set(traceId);
    }

    public static String get() {
        return TRACE_ID.get();
    }

    public static void clear() {
        TRACE_ID.remove();
    }
}
