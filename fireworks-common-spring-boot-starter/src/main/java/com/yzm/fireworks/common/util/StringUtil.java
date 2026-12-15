package com.yzm.fireworks.common.util;

import lombok.experimental.UtilityClass;
import org.springframework.util.StringUtils;

import static com.yzm.fireworks.common.constants.StringPool.*;

@UtilityClass
public class StringUtil {

    // ==================== 截断 ====================

    /**
     * 截断到指定长度，超出部分用 {@code "..."} 表示。
     *
     * @param str       原字符串
     * @param maxLength 结果的最大长度（含后缀），非负
     * @return 长度不超过 {@code maxLength} 的字符串；{@code null} 原样返回
     */
    public static String truncate(String str, int maxLength) {
        return truncate(str, maxLength, TRUNCATED_SUFFIX);
    }

    /**
     * 截断到指定长度，超出部分用 {@code suffix} 表示。
     * <p>
     * <b>后缀计入 {@code maxLength}</b>：返回值长度恒 ≤ {@code maxLength}。
     * 旧实现是 {@code substring(0, maxLength) + suffix}，结果长度为
     * {@code maxLength + suffix.length()}，放进 {@code VARCHAR(maxLength)} 仍然超长。
     * <p>
     * 后缀本身不短于 {@code maxLength} 时，只能截断后缀本身（保留可辨识的前缀）。
     *
     * @param str       原字符串
     * @param maxLength 结果的最大长度（含后缀），非负
     * @param suffix    截断标记，可为 {@code null}（等价空串）
     * @return 长度不超过 {@code maxLength} 的字符串；{@code null} 原样返回
     */
    public static String truncate(String str, int maxLength, String suffix) {
        if (str == null || maxLength < 0 || str.length() <= maxLength) {
            return str;
        }
        String tail = suffix == null ? EMPTY : suffix;
        if (tail.length() >= maxLength) {
            return tail.substring(0, maxLength);
        }
        return str.substring(0, maxLength - tail.length()) + tail;
    }

    // ==================== 去除前后缀 ====================

    public static String removePrefix(String str, String prefix) {
        if (!StringUtils.hasText(str) || !StringUtils.hasText(prefix)) {
            return str;
        }
        if (str.startsWith(prefix)) {
            return str.substring(prefix.length());
        }
        return str;
    }

    public static String removeSuffix(String str, String suffix) {
        if (!StringUtils.hasText(str) || !StringUtils.hasText(suffix)) {
            return str;
        }
        if (str.endsWith(suffix)) {
            return str.substring(0, str.length() - suffix.length());
        }
        return str;
    }

    // ==================== 子串提取 ====================

    public static String substringBefore(String str, String separator) {
        if (!StringUtils.hasText(str) || separator == null) {
            return str;
        }
        int index = str.indexOf(separator);
        return index < 0 ? str : str.substring(0, index);
    }

    public static String substringAfter(String str, String separator) {
        if (!StringUtils.hasText(str) || separator == null) {
            return str;
        }
        int index = str.indexOf(separator);
        if (index < 0) {
            return EMPTY;
        }
        return str.substring(index + separator.length());
    }

    public static String substringBeforeLast(String str, String separator) {
        if (!StringUtils.hasText(str) || separator == null) {
            return str;
        }
        int index = str.lastIndexOf(separator);
        return index < 0 ? str : str.substring(0, index);
    }

    public static String substringAfterLast(String str, String separator) {
        if (!StringUtils.hasText(str) || separator == null) {
            return str;
        }
        int index = str.lastIndexOf(separator);
        if (index < 0) {
            return EMPTY;
        }
        return str.substring(index + separator.length());
    }

    // ==================== 默认值 ====================

    public static String defaultIfBlank(String str, String defaultStr) {
        return StringUtils.hasText(str) ? str : defaultStr;
    }

    public static String defaultIfNull(String str, String defaultStr) {
        return str != null ? str : defaultStr;
    }

    /**
     * 返回第一个非空白（trim 后有内容）的值，全为空则返回 {@code null}。
     * <p>返回值已去除首尾空白。
     */
    public static String firstNonBlank(CharSequence... values) {
        if (values != null) {
            for (CharSequence value : values) {
                if (StringUtils.hasText(value)) {
                    return value.toString().trim();
                }
            }
        }
        return null;
    }

    // ==================== 掩码 ====================

    public static String mask(String str, int start, int end) {
        return mask(str, start, end, '*');
    }

    public static String mask(String str, int start, int end, char maskChar) {
        if (!StringUtils.hasText(str)) {
            return str;
        }
        if (start < 0 || end < 0 || start >= end || end > str.length()) {
            return str;
        }
        char[] chars = str.toCharArray();
        for (int i = start; i < end; i++) {
            chars[i] = maskChar;
        }
        return String.valueOf(chars);
    }

    public static String maskAll(String str) {
        return maskAll(str, '*');
    }

    public static String maskAll(String str, char maskChar) {
        if (!StringUtils.hasText(str)) {
            return str;
        }
        return String.valueOf(maskChar).repeat(str.length());
    }

    // ==================== 驼峰 ↔ 连字符 ====================

    public static String camelToHyphen(String str) {
        if (!StringUtils.hasText(str)) {
            return str;
        }
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            if (Character.isUpperCase(c)) {
                if (i > 0) {
                    result.append('-');
                }
                result.append(Character.toLowerCase(c));
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }

    public static String hyphenToCamel(String str) {
        if (!StringUtils.hasText(str)) {
            return str;
        }
        StringBuilder result = new StringBuilder();
        boolean nextUpper = false;
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            if (c == '-') {
                nextUpper = true;
            } else if (nextUpper) {
                result.append(Character.toUpperCase(c));
                nextUpper = false;
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }

    // ==================== 统计 ====================

    public static int countMatches(String str, String sub) {
        if (!StringUtils.hasText(str) || sub == null || sub.isEmpty()) {
            return 0;
        }
        int count = 0;
        int index = 0;
        while ((index = str.indexOf(sub, index)) >= 0) {
            count++;
            index += sub.length();
        }
        return count;
    }
}
