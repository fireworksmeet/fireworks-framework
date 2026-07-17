package com.yzm.fireworks.webmvc.util;

import com.yzm.fireworks.api.util.EnumUtil;
import com.yzm.fireworks.webmvc.enums.ClientType;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;
import nl.basjes.parse.useragent.UserAgent;
import nl.basjes.parse.useragent.UserAgentAnalyzer;
import org.springframework.util.DigestUtils;
import org.springframework.util.ObjectUtils;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static com.yzm.fireworks.common.constants.StringPool.UNKNOWN;
import static com.yzm.fireworks.common.constants.StringPool.VERTICAL_BAR;

/**
 * 客户端信息工具。
 * <p>
 * 职责边界：
 * <ul>
 *   <li>UA 解析委托 Yauaa；</li>
 *   <li>IP 采信规则为框架自定义；</li>
 *   <li>客户端类型 / 版本 / 设备 ID 来自收敛后的自定义头；</li>
 *   <li>平台 / 设备形态 / OS 版本 / 品牌 / 型号由 UA 推断并返回枚举或字符串；</li>
 *   <li>指纹只由设备属性生成，绝不包含 IP——网络位置变化不应改变设备身份。</li>
 * </ul>
 *
 * @author JYuan
 */
@Slf4j
@UtilityClass
public class ClientInfoUtil {

    /** 客户端类型头：只接受 {@link ClientType#getCode()} 的数字文本。 */
    public static final String HEADER_CLIENT_TYPE = "X-Client-Type";

    /** 客户端版本头：原生 App / 桌面客户端版本。 */
    public static final String HEADER_CLIENT_VERSION = "X-Client-Version";

    /** 设备 ID 头：客户端生成并持久化的稳定设备标识。 */
    public static final String HEADER_DEVICE_ID = "X-Device-Id";

    /**
     * UA 解析开关，由 {@code WebMvcAutoConfiguration} 设置。
     * -- SETTER -- 仅供框架内部调用。
     * -- GETTER -- UA 解析是否已开启。
     */
    @Getter
    @Setter
    private static volatile boolean uaEnabled = false;

    private static final List<String> CLIENT_IP_HEADERS = List.of("X-Forwarded-For", "X-Real-IP");

    private static class AnalyzerHolder {
        static final UserAgentAnalyzer INSTANCE = UserAgentAnalyzer
                .newBuilder()
                .hideMatcherLoadStats()
                .withCache(10000)
                .withField("OperatingSystemName")
                .withField("OperatingSystemVersion")
                .withField("DeviceBrand")
                .withField("DeviceName")
                .immediateInitialization()
                .build();
    }

    public static UserAgentAnalyzer getAnalyzer() {
        if (!uaEnabled) {
            throw new IllegalStateException(
                    "UA 解析未开启，请设置 fireworks.webmvc.client-info.enabled=true");
        }
        return AnalyzerHolder.INSTANCE;
    }

    /**
     * 获取客户端 IP：只有直连对端是内网 / 环回地址时才采信代理头。
     */
    public static String getClientIp(HttpServletRequest request) {
        if (ObjectUtils.isEmpty(request)) {
            return UNKNOWN;
        }
        String remoteIp = IpAddressUtils.normalize(request.getRemoteAddr());
        if (remoteIp == null) {
            return request.getRemoteAddr();
        }
        if (!IpAddressUtils.isLocal(remoteIp)) {
            return remoteIp;
        }
        for (String header : CLIENT_IP_HEADERS) {
            String clientIp = resolveClientIpFromChain(request.getHeader(header));
            if (clientIp != null) {
                return clientIp;
            }
        }
        return remoteIp;
    }

    private static String resolveClientIpFromChain(String headerValue) {
        if (!StringUtils.hasText(headerValue) || UNKNOWN.equalsIgnoreCase(headerValue.trim())) {
            return null;
        }
        String[] chain = headerValue.split(",");
        String fallback = null;
        for (int i = chain.length - 1; i >= 0; i--) {
            String candidate = IpAddressUtils.normalize(chain[i]);
            if (candidate == null) {
                continue;
            }
            fallback = candidate;
            if (IpAddressUtils.isPublic(candidate)) {
                return candidate;
            }
        }
        return fallback;
    }

    /**
     * 获取完整客户端信息（业务侧统一入口）。
     */
    public static ClientInfo getClientInfo(HttpServletRequest request) {
        String ip = getClientIp(request);
        String userAgent = getUserAgentString(request);
        UserAgent ua = parseUserAgent(userAgent);

        ClientType clientType = resolveClientType(request);
        String clientVersion = resolveHeader(request, HEADER_CLIENT_VERSION);
        String os = extractField(ua, "OperatingSystemName");
        String osVersion = extractField(ua, "OperatingSystemVersion");
        String deviceId = resolveHeader(request, HEADER_DEVICE_ID);
        String deviceBrand = extractField(ua, "DeviceBrand");
        String deviceModel = extractField(ua, "DeviceName");
        String fingerprint = generateFingerprint(
                clientType, clientVersion, deviceId, userAgent, os, osVersion, deviceBrand, deviceModel);

        return ClientInfo.builder()
                .ip(ip)
                .clientType(clientType)
                .clientVersion(clientVersion)
                .userAgent(userAgent)
                .os(os)
                .osVersion(osVersion)
                .deviceId(deviceId)
                .deviceBrand(deviceBrand)
                .deviceModel(deviceModel)
                .fingerprint(fingerprint)
                .build();
    }

    private static UserAgent parseUserAgent(String userAgent) {
        if (!uaEnabled || !StringUtils.hasText(userAgent) || UNKNOWN.equals(userAgent)) {
            return null;
        }
        try {
            return AnalyzerHolder.INSTANCE.parse(userAgent);
        } catch (Exception e) {
            log.warn("[ClientInfoUtil] 解析 UserAgent 失败", e);
            return null;
        }
    }

    private static String extractField(UserAgent ua, String fieldName) {
        if (ua == null) {
            return UNKNOWN;
        }
        String value = ua.getValue(fieldName);
        return StringUtils.hasText(value) && !UNKNOWN.equals(value) ? value : UNKNOWN;
    }

    private static String getUserAgentString(HttpServletRequest request) {
        if (request == null) {
            return UNKNOWN;
        }
        String ua = request.getHeader("User-Agent");
        return StringUtils.hasText(ua) ? ua : UNKNOWN;
    }

    private static String resolveHeader(HttpServletRequest request, String name) {
        if (request == null) {
            return UNKNOWN;
        }
        String value = request.getHeader(name);
        return StringUtils.hasText(value) ? value.trim() : UNKNOWN;
    }

    /**
     * X-Client-Type 契约只接受 ClientType.code 的数字文本，不接受枚举名、别名或 UA 推断；
     * 缺失或非法值统一为 UNKNOWN。
     */
    private static ClientType resolveClientType(HttpServletRequest request) {
        String value = resolveHeader(request, HEADER_CLIENT_TYPE);
        if (!StringUtils.hasText(value) || UNKNOWN.equals(value)) {
            return ClientType.UNKNOWN;
        }
        try {
            ClientType reported = EnumUtil.match(ClientType.class, Integer.valueOf(value.trim()));
            return reported == null ? ClientType.UNKNOWN : reported;
        } catch (NumberFormatException e) {
            return ClientType.UNKNOWN;
        }
    }

    /**
     * 设备指纹：只用设备属性，不含 IP。
     */
    private static String generateFingerprint(ClientType clientType, String clientVersion, String deviceId,
                                              String userAgent, String os, String osVersion,
                                              String deviceBrand, String deviceModel) {
        String raw = value(clientType == null ? null : clientType.name())
                + VERTICAL_BAR + value(clientVersion)
                + VERTICAL_BAR + value(deviceId)
                + VERTICAL_BAR + value(userAgent)
                + VERTICAL_BAR + value(os)
                + VERTICAL_BAR + value(osVersion)
                + VERTICAL_BAR + value(deviceBrand)
                + VERTICAL_BAR + value(deviceModel);
        return DigestUtils.md5DigestAsHex(raw.getBytes(StandardCharsets.UTF_8));
    }

    private static String value(String value) {
        return StringUtils.hasText(value) ? value : "";
    }

    /**
     * 客户端信息快照。
     */
    @Data
    @Builder
    public static class ClientInfo {
        private String ip;
        private ClientType clientType;
        private String clientVersion;
        private String userAgent;
        private String os;
        private String osVersion;
        private String deviceId;
        private String deviceBrand;
        private String deviceModel;
        private String fingerprint;

        /**
         * 业务落库用的设备 ID：优先客户端稳定 ID，未上报时回退到设备指纹。
         */
        public String effectiveDeviceId() {
            return StringUtils.hasText(deviceId) && !UNKNOWN.equals(deviceId) ? deviceId : fingerprint;
        }

        /**
         * OS 展示文本：名称和版本都存在时拼接，例如 Windows 10.0 / Android 14。
         */
        public String osLabel() {
            boolean hasOs = StringUtils.hasText(os) && !UNKNOWN.equals(os);
            boolean hasVersion = StringUtils.hasText(osVersion) && !UNKNOWN.equals(osVersion);
            if (hasOs && hasVersion) {
                return os + " " + osVersion;
            }
            if (hasOs) {
                return os;
            }
            if (hasVersion) {
                return osVersion;
            }
            return UNKNOWN;
        }
    }
}
