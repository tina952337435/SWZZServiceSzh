package swzzmodeserver.tools;

import lombok.Data;

/**
 * 通用接口返回 { code, msg, data }
 * code=0 成功，非 0 失败
 */
@Data
public class ApiResult<T> {
    private int code;
    private String msg;
    private T data;

    public static <T> ApiResult<T> ok(T data) {
        ApiResult<T> r = new ApiResult<>();
        r.code = 0;
        r.msg = "操作成功";
        r.data = data;
        return r;
    }

    public static <T> ApiResult<T> fail(String msg) {
        ApiResult<T> r = new ApiResult<>();
        r.code = -1;
        r.msg = msg;
        r.data = null;
        return r;
    }
}
