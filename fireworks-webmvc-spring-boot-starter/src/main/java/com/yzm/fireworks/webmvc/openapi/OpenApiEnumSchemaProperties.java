package com.yzm.fireworks.webmvc.openapi;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * 枚举 Schema 扩展配置
 * <p>
 * 用于把「枚举常量名」与「展示文案」写进 OpenAPI 文档，供前端 codegen 生成有意义的枚举 / 常量类。
 * 只控制<b>扩展键</b>，不控制是否生成枚举值域——值域由 springdoc / swagger-core 生成。
 *
 * @author JYuan
 */
@Data
@ConfigurationProperties(prefix = "fireworks.webmvc.openapi.enum-schema")
public class OpenApiEnumSchemaProperties {

    /**
     * 是否注入枚举扩展（默认开启）
     */
    private boolean enabled = true;

    /**
     * 枚举常量名扩展键
     * <p>
     * 与 schema 的 {@code enum} 数组<b>等长同序</b>，内容为 Java 常量名（如 {@code WEB}）。
     * <p>
     * 默认只写事实标准 {@code x-enum-varnames}；使用 NSwag 等认 {@code x-enumNames} 的生成器时追加该键即可，
     * 两个键可以同时存在，互不影响。
     * <p>
     * 置为空列表可关闭成员名扩展。
     */
    private List<String> varnamesKeys = new ArrayList<>(List.of("x-enum-varnames"));

    /**
     * 枚举描述扩展键
     * <p>
     * 与 {@code enum} 数组<b>等长同序</b>，内容为 {@link com.yzm.fireworks.api.enums.CodeEnum#getLabel()}。
     * 枚举未实现 {@code CodeEnum}、或任一常量文案为空时<b>整组不输出</b>，避免出现长度不一致的数组。
     * <p>
     * 置为空列表可关闭描述扩展。
     */
    private List<String> descriptionsKeys = new ArrayList<>(List.of("x-enum-descriptions"));
}
