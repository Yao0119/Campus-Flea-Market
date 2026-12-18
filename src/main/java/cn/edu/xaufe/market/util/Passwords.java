package cn.edu.xaufe.market.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * 口令哈希与校验工具类。
 * 采用 PBKDF2WithHmacSHA256 与 16 字节随机盐生成摘要，存储格式为“迭代次数:Base64盐:Base64摘要”。
 */
public final class Passwords {
    private static final int ITERATIONS = 120_000;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder ENCODE = Base64.getEncoder();
    private static final Base64.Decoder DECODE = Base64.getDecoder();

    private Passwords() {}

    /**
     * 为明文密码生成带随机盐的 PBKDF2 摘要字符串。
     */
    public static String hash(String password) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        byte[] digest = derive(password, salt, ITERATIONS);
        return ITERATIONS + ":" + ENCODE.encodeToString(salt) + ":" + ENCODE.encodeToString(digest);
    }

    /**
     * 校验明文密码是否与存储摘要匹配；校验异常或迭代次数超出安全区间时返回 false。
     */
    public static boolean matches(String password, String encoded) {
        try {
            String[] parts = encoded.split(":");
            int iterations = Integer.parseInt(parts[0]);
            if (iterations < 100_000 || iterations > 1_000_000) {
                return false;
            }
            byte[] candidate = derive(password, DECODE.decode(parts[1]), iterations);
            // 使用恒定时间比对，避免时序侧信道泄露
            return MessageDigest.isEqual(candidate, DECODE.decode(parts[2]));
        } catch (IllegalArgumentException | IndexOutOfBoundsException error) {
            return false;
        }
    }

    /** 派生 256 位密钥摘要，并在结束后擦除内存中的明文口令字符数组。 */
    private static byte[] derive(String password, byte[] salt, int iterations) {
        PBEKeySpec key = new PBEKeySpec(password.toCharArray(), salt, iterations, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(key).getEncoded();
        } catch (GeneralSecurityException error) {
            throw new IllegalStateException("PBKDF2WithHmacSHA256 unavailable", error);
        } finally {
            key.clearPassword();
        }
    }
}
