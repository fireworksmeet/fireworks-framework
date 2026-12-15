package com.yzm.fireworks.webmvc.openapi;

import io.swagger.v3.core.converter.ModelConverter;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * 枚举文档扩展自动配置
 * <p>
 * 【注册方式】springdoc 的 {@code ModelConverterRegistrar} 会收集容器中<b>所有</b>
 * {@link ModelConverter} Bean 并注册进全局 {@code ModelConverters}，因此这里只需要把转换器声明成 Bean，
 * 不需要（也无法）手工往 {@code ModelConverters} 里塞——那是全局单例，绕过容器会污染其他上下文。
 * <p>
 * 【为什么单独一个自动配置类】{@code @ConditionalOnClass} 的隔离需要发生在类级别，
 * 否则 swagger-core 缺席时本类的方法签名会先一步触发类加载失败。
 * <p>
 * 【文档关闭时】springdoc 的 {@code api-docs.enabled=false}（如生产环境）下整个类不生效，
 * 转换器与配置属性都不注入，避免为空转的文档链路创建 Bean。
 *
 * @author JYuan
 */
@AutoConfiguration
@ConditionalOnClass(ModelConverter.class)
@ConditionalOnProperty(prefix = "springdoc.api-docs", name = "enabled",
        havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(OpenApiEnumSchemaProperties.class)
public class OpenApiEnumAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(EnumSchemaExtensionConverter.class)
    @ConditionalOnProperty(prefix = "fireworks.webmvc.openapi.enum-schema", name = "enabled",
            havingValue = "true", matchIfMissing = true)
    public EnumSchemaExtensionConverter enumSchemaExtensionConverter(OpenApiEnumSchemaProperties properties) {
        return new EnumSchemaExtensionConverter(properties);
    }
}
