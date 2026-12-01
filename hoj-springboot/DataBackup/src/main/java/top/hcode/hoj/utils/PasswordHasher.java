package top.hcode.hoj.utils;

import cn.hutool.crypto.SecureUtil;
import de.mkammerer.argon2.Argon2;
import de.mkammerer.argon2.Argon2Factory;

import java.util.regex.Pattern;

/**
 * 密码哈希工具（部署站定制，替代裸 MD5 存储）
 *
 * 算法：argon2id（de.mkammerer:argon2-jvm），参数 m=65536KiB(64MiB) t=3 p=4，
 * 随机盐内嵌于 PHC 格式串（$argon2id$v=19$m=65536,t=3,p=4$<salt>$<hash>）。
 *
 * 输入为 md5(明文)，即 argon2id(md5(password))：
 * 既有 464 行存量 MD5 可离线无损包裹迁移（用户无感），
 * 安全性由外层 argon2id 主导（慢哈希+独立盐），MD5 仅作输入变换。
 *
 * 存储列 user_info.password varchar(100)，PHC 串长 97，兼容。
 */
public class PasswordHasher {

    private static final Argon2 ARGON2 =
            Argon2Factory.create(Argon2Factory.Argon2Types.ARGON2id);

    private static final int ITERATIONS = 3;
    private static final int MEMORY_KIB = 65536;
    private static final int PARALLELISM = 4;

    /** 旧格式：裸 32 位 hex MD5，仅用于迁移窗口的防御性回退校验 */
    private static final Pattern LEGACY_MD5 = Pattern.compile("^[0-9a-fA-F]{32}$");

    /** 对明文密码做加盐慢哈希，入库用 */
    public static String encode(String rawPassword) {
        return ARGON2.hash(ITERATIONS, MEMORY_KIB, PARALLELISM, md5Wrap(rawPassword));
    }

    /** 校验：输入明文 vs 库内存储值 */
    public static boolean matches(String rawPassword, String stored) {
        if (stored == null || rawPassword == null) {
            return false;
        }
        if (isLegacyMd5(stored)) {
            // 迁移尚未覆盖到的行（理论上仅在迁移与重启间隙存在），回退旧算法保证可用
            return stored.equalsIgnoreCase(SecureUtil.md5(rawPassword));
        }
        return ARGON2.verify(stored, md5Wrap(rawPassword));
    }

    public static boolean isLegacyMd5(String stored) {
        return stored != null && LEGACY_MD5.matcher(stored).matches();
    }

    private static char[] md5Wrap(String rawPassword) {
        return SecureUtil.md5(rawPassword).toCharArray();
    }
}
