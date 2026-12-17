package com.yzm.fireworks.common.util.crypto;

import com.yzm.fireworks.common.util.HashUtil;
import lombok.experimental.UtilityClass;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 密码工具类（BCrypt）。
 *
 * <p>职责：用户密码的哈希与校验。业务侧只依赖本工具类，不直接依赖 BCrypt 实现；
 * 后续如需升级算法或调整 cost，只需修改本类，业务代码不需要跟着改。
 *
 * <p>为什么用 BCrypt：
 * <ul>
 *   <li>内置随机盐，相同密码每次加密结果不同，天然防彩虹表。</li>
 *   <li>cost 参数控制计算成本，硬件升级后可调高，已加密的密码无需重加密。</li>
 *   <li>依赖 org.mindrot:jbcrypt，fireworks-common 已引入，无需额外依赖。</li>
 * </ul>
 *
 * <p>不要用此类做非密码场景的哈希，手机号/邮箱等查询型哈希请用 {@link HashUtil#hmacSha256}。
 *
 * @author JYuan
 */
@UtilityClass
public class PasswordUtil {

    /**
     * 默认 BCrypt cost：12，安全性与性能的折中。
     */
    public static final int DEFAULT_COST = 12;

    /**
     * 允许的最小 cost；低于 10 不推荐用于生产环境。
     */
    public static final int MIN_COST = 10;

    /**
     * BCrypt 支持的最大 cost。
     */
    public static final int MAX_COST = 31;

    private static final Pattern BCRYPT_HASH_PATTERN =
            Pattern.compile("^\\$2[aby]\\$(\\d{2})\\$[./A-Za-z0-9]{53}$");

    /**
     * 使用默认 cost 加密密码。
     *
     * @param rawPassword 明文密码
     * @return BCrypt 哈希值（含盐，可直接存库）
     */
    public static String encode(String rawPassword) {
        return encode(rawPassword, DEFAULT_COST);
    }

    /**
     * 使用指定 cost 加密密码。
     *
     * @param rawPassword 明文密码
     * @param cost        计算成本，范围 {@link #MIN_COST} ~ {@link #MAX_COST}
     * @return BCrypt 哈希值（含盐，可直接存库）
     */
    public static String encode(String rawPassword, int cost) {
        Assert.hasText(rawPassword, "rawPassword must not be blank");
        Assert.isTrue(cost >= MIN_COST && cost <= MAX_COST,
                "cost must be between " + MIN_COST + " and " + MAX_COST);
        return BCrypt.hashpw(rawPassword, BCrypt.gensalt(cost));
    }

    /**
     * 校验密码。输入为空、哈希为空或哈希格式非法时一律返回 false，避免认证链路抛出 500。
     *
     * @param rawPassword     明文密码
     * @param encodedPassword 库中存储的哈希值
     * @return true=匹配
     */
    public static boolean matches(String rawPassword, String encodedPassword) {
        if (!StringUtils.hasText(rawPassword) || !StringUtils.hasText(encodedPassword)) {
            return false;
        }
        if (!BCRYPT_HASH_PATTERN.matcher(encodedPassword).matches()) {
            return false;
        }
        try {
            return BCrypt.checkpw(rawPassword, encodedPassword);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * 判断已有哈希是否需要按当前默认 cost 重新哈希。
     * <p>
     * 登录成功后可按此判断做平滑升级：旧 cost 哈希在校验通过时重新 encode 并落库。
     *
     * @param encodedPassword 库中存储的哈希值
     * @return true=需要重算；格式非法或 cost 低于默认值
     */
    public static boolean needsRehash(String encodedPassword) {
        if (!StringUtils.hasText(encodedPassword)) {
            return true;
        }
        Matcher matcher = BCRYPT_HASH_PATTERN.matcher(encodedPassword);
        if (!matcher.matches()) {
            return true;
        }
        try {
            return Integer.parseInt(matcher.group(1)) < DEFAULT_COST;
        } catch (NumberFormatException e) {
            return true;
        }
    }
}
