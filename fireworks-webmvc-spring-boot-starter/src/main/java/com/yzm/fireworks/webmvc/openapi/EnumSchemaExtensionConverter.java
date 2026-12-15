package com.yzm.fireworks.webmvc.openapi;

import com.fasterxml.jackson.databind.type.TypeFactory;
import com.yzm.fireworks.api.enums.CodeEnum;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverter;
import io.swagger.v3.core.converter.ModelConverterContext;
import io.swagger.v3.oas.models.media.Schema;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * 为枚举 schema 注入 {@code x-enum-varnames} / {@code x-enum-descriptions}。
 * <p>
 * 【要解决的问题】{@code @Schema(enumAsRef = true)} 只让枚举成为具名组件，{@code enum} 数组里是
 * {@code @JsonValue} 的编码（如 {@code [10, 20, 30]}），没有常量名。前端 codegen 只能得到
 * {@code 10 | 20 | 30} 这样的字面量，想生成枚举类就得自己猜命名，而后端改名前端无感。
 * <p>
 * 【为什么用 ModelConverter 而不是 OpenApiCustomizer】转换器能拿到 {@link Class} 本身，
 * 直接读出 {@code getEnumConstants()}，不需要按组件名反查类（重名、内部类都会让反查不可靠）；
 * 同时内联枚举（未标 {@code enumAsRef}）也会经过这里，一处覆盖两种形态。
 * <p>
 * 【为什么不能只写注解】{@code @Schema(extensions = ...)} 只能标在字段上、且要逐项手写常量名，
 * 与实际 {@code name()} 必然漂移；组件级 schema 由 springdoc 自动生成，注解根本触达不到。
 * <p>
 * 【顺序契约】{@code enum} 数组与扩展数组都源自 {@code getEnumConstants()}，天然同序；
 * 一旦数量对不上（例如业务自定义了序列化）说明假设被破坏，此时<b>宁可不写</b>也不能写出错位的文档。
 *
 * @author JYuan
 */
@Slf4j
public class EnumSchemaExtensionConverter implements ModelConverter {

    private final OpenApiEnumSchemaProperties properties;

    public EnumSchemaExtensionConverter(OpenApiEnumSchemaProperties properties) {
        this.properties = properties;
    }

    @Override
    public Schema<?> resolve(AnnotatedType type, ModelConverterContext context, Iterator<ModelConverter> chain) {
        Schema<?> schema = chain.hasNext() ? chain.next().resolve(type, context, chain) : null;
        if (schema == null) {
            return null;
        }
        // 只处理枚举类型本身；集合、Optional 等包装类型会由其元素类型再次进入本方法
        Class<?> enumClass = rawClass(type.getType());
        if (enumClass == null || !enumClass.isEnum()) {
            return schema;
        }
        Schema<?> target = targetSchema(schema, context);
        if (target != null && target.getEnum() != null && !target.getEnum().isEmpty()) {
            decorate(target, enumClass);
        }
        return schema;
    }

    /**
     * 从 {@link Type} 还原原始 Class。
     * <p>
     * 【为什么不能直接 {@code instanceof Class}】swagger-core 解析<b>属性</b>时传进来的是 Jackson 的
     * {@code JavaType}（它实现了 {@code Type}，但并不是 {@code Class}），此时 {@code instanceof Class}
     * 恒为 false，转换器会静默失效——只有从 {@code AnnotatedType} 入口进来时才恰好是 {@code Class}。
     * 这类"看似生效、实则不生效"的分支必须在真实解析路径上验证过。
     */
    private Class<?> rawClass(Type type) {
        if (type == null) {
            return null;
        }
        try {
            return TypeFactory.defaultInstance().constructType(type).getRawClass();
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * 找到真正承载 {@code enum} 的 schema。
     * <p>
     * {@code enumAsRef = true} 时本方法拿到的是 {@code $ref}，真正的组件 schema 由 swagger-core
     * 在链尾的 {@code ModelResolver} 里 {@code defineModel} 注册，必须从 context 反查——
     * OAS 3.0 规定 {@code $ref} 的兄弟节点被忽略，把扩展挂在 {@code $ref} 上等于没写。
     */
    private Schema<?> targetSchema(Schema<?> schema, ModelConverterContext context) {
        String ref = schema.get$ref();
        if (ref == null) {
            return schema;
        }
        Map<String, Schema> definedModels = context.getDefinedModels();
        if (definedModels == null) {
            return null;
        }
        int index = ref.lastIndexOf('/');
        String name = index < 0 ? ref : ref.substring(index + 1);
        return definedModels.get(name);
    }

    private void decorate(Schema<?> schema, Class<?> enumClass) {
        Object[] constants = enumClass.getEnumConstants();
        List<?> values = schema.getEnum();
        if (values.size() != constants.length) {
            log.warn("枚举 {} 的文档值域数量（{}）与常量数量（{}）不一致，已跳过枚举扩展注入",
                    enumClass.getName(), values.size(), constants.length);
            return;
        }

        List<String> varnames = new ArrayList<>(constants.length);
        List<String> descriptions = new ArrayList<>(constants.length);
        boolean describable = true;
        for (Object constant : constants) {
            Enum<?> enumConstant = (Enum<?>) constant;
            varnames.add(enumConstant.name());
            if (enumConstant instanceof CodeEnum<?> codeEnum && codeEnum.getLabel() != null) {
                descriptions.add(codeEnum.getLabel());
            } else {
                // 任一常量缺文案就整组不输出，保证「等长同序」不会因为 null 占位而失真
                describable = false;
            }
        }

        putExtensions(schema, properties.getVarnamesKeys(), varnames);
        if (describable) {
            putExtensions(schema, properties.getDescriptionsKeys(), descriptions);
        }
    }

    private void putExtensions(Schema<?> schema, List<String> keys, List<String> values) {
        if (keys == null || keys.isEmpty()) {
            return;
        }
        for (String key : keys) {
            if (key == null || key.isBlank()) {
                continue;
            }
            // x- 前缀是 OpenAPI 的硬要求，不带前缀的键在规范上非法，部分生成器会直接丢弃
            if (!key.startsWith("x-")) {
                log.warn("枚举扩展键 {} 不是合法的 vendor extension（必须以 x- 开头），已跳过", key);
                continue;
            }
            // 显式写在 @Schema(extensions = ...) 上的值优先，框架只做兜底
            Map<String, Object> extensions = schema.getExtensions();
            if (extensions != null && extensions.containsKey(key)) {
                continue;
            }
            schema.addExtension(key, values);
        }
    }
}
