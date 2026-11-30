package swzzmodeserver.tools;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

/**
 * OnlyOffice DocumentServer 的 JWT 签名 / 校验（HS256）。
 *
 * <p>DocumentServer 7.2 以后默认开启 JWT：打开编辑器时必须把签名后的 <code>token</code> 放进
 * config，保存回调时它会把回调 body 再签一份放在 <code>Authorization: Bearer &lt;token&gt;</code> 里。
 * 密钥就是 DocumentServer 容器启动参数里的 {@code JWT_SECRET}，两边必须一模一样（UTF-8 字节直接当 HMAC key）。
 *
 * <p><b>为什么不复用 {@link JwtUtil}</b>：{@code JwtUtil} 用的是 jjwt，它的 {@code signWith(alg, String)}
 * 会把字符串当 <b>base64</b> 解码后再当密钥；java-jwt 3.8.2 又没有「任意 JSON 当 payload」的入口
 * （{@code JWTCreator.Builder} 只能逐个 claim 拼）。OnlyOffice 要的是「整个 config 对象序列化后原样当 payload」，
 * 所以这里直接按 RFC 7519 拼三段，密钥用 UTF-8 原始字节，语义最清楚、不会被库的隐式行为坑到。
 *
 * <p>密钥留空表示 DocumentServer 没开 JWT：{@link #sign} 返回 null，{@link #verify} 直接放行。
 */
public final class OnlyOfficeJwtUtil {

    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    /** 固定头：OnlyOffice 只支持 HS256 */
    private static final String HEADER_JSON = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";

    private OnlyOfficeJwtUtil() {
    }

    /**
     * 对一段 JSON 签名。
     *
     * @param payloadJson 要签名的 JSON（OnlyOffice 的 config 对象 / 回调 body 原串）
     * @param secret      JWT_SECRET；为空表示不启用 JWT
     * @return 三段式 token；secret 为空时返回 null
     */
    public static String sign(String payloadJson, String secret) {
        if (payloadJson == null || secret == null || secret.isEmpty()) {
            return null;
        }
        String head = ENCODER.encodeToString(HEADER_JSON.getBytes(StandardCharsets.UTF_8));
        String body = ENCODER.encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));
        String signingInput = head + "." + body;
        return signingInput + "." + ENCODER.encodeToString(hmac(signingInput, secret));
    }

    /**
     * 校验 token 签名。
     *
     * @param token  带不带 "Bearer " 前缀都行
     * @param secret JWT_SECRET；为空表示不启用 JWT，直接返回 true
     */
    public static boolean verify(String token, String secret) {
        if (secret == null || secret.isEmpty()) {
            return true; // 服务器没开 JWT，不做校验
        }
        if (token == null || token.isEmpty()) {
            return false;
        }
        String jwt = token.trim();
        if (jwt.regionMatches(true, 0, "Bearer ", 0, 7)) {
            jwt = jwt.substring(7).trim();
        }
        int lastDot = jwt.lastIndexOf('.');
        if (lastDot <= 0) {
            return false;
        }
        String signingInput = jwt.substring(0, lastDot);
        String expected = ENCODER.encodeToString(hmac(signingInput, secret));
        // 定长比较，避免按字节提前返回带来的时序差异
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                jwt.substring(lastDot + 1).getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 取出 token 的 payload（<b>不校验签名</b>），用于回调验签后读 body。
     * 解析失败返回 null。
     */
    public static String payload(String token) {
        if (token == null || token.isEmpty()) {
            return null;
        }
        String jwt = token.trim();
        if (jwt.regionMatches(true, 0, "Bearer ", 0, 7)) {
            jwt = jwt.substring(7).trim();
        }
        String[] parts = jwt.split("\\.");
        if (parts.length < 2) {
            return null;
        }
        try {
            return new String(DECODER.decode(parts[1]), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }

    private static byte[] hmac(String input, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return mac.doFinal(input.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("OnlyOffice JWT 签名失败: " + e.getMessage(), e);
        }
    }
}
