package com.yzm.fireworks.common.util;

import lombok.experimental.UtilityClass;
import org.springframework.core.annotation.AnnotatedElementUtils;

import java.lang.annotation.Annotation;
import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Set;

/**
 * 注解查找工具：框架内所有「找注解」的地方统一走这里。
 * <p>
 * 一律使用 {@link AnnotatedElementUtils} 的 <b>merged</b> 语义：支持 Spring 的合并注解
 * （{@code @AliasFor}）与元注解（自定义注解上再标目标注解）；各调用点不要再各自
 * {@code element.getAnnotation(...)}（拿不到元注解）或直接调 {@code AnnotatedElementUtils}。
 *
 * @author JYuan
 */
@UtilityClass
public class AnnotationUtil {

    /**
     * 在元素上查找注解（含元注解与合并属性）。
     *
     * @param element 目标元素，可为 {@code null}
     * @param type    注解类型
     * @return 命中的注解；无则为 {@code null}
     */
    public static <A extends Annotation> A find(AnnotatedElement element, Class<A> type) {
        return element == null ? null : AnnotatedElementUtils.findMergedAnnotation(element, type);
    }

    /**
     * 在元素上查找所有注解（用于可重复注解的容器展开之外的场景）。
     *
     * @param element 目标元素，可为 {@code null}
     * @param type    注解类型
     * @return 命中的注解集合；无则为空集合
     */
    public static <A extends Annotation> Set<A> findAll(AnnotatedElement element, Class<A> type) {
        return element == null
                ? Collections.emptySet()
                : AnnotatedElementUtils.findAllMergedAnnotations(element, type);
    }

    /**
     * 方法优先、声明类兜底：方法上没有就取类上的（类级统一声明）。
     * <p>
     * 这是<b>优先级约定</b>，集中在这里是为了让"方法 + 类"的注解查找只遵循一套规则；
     * 若某处需要相反的优先级（类覆盖方法）、或只查方法不查类，请直接用 {@link #find}。
     *
     * @param method 目标方法，可为 {@code null}
     * @param type   注解类型
     * @return 命中的注解；方法与类上都没有则为 {@code null}
     */
    public static <A extends Annotation> A findOnMethodOrClass(Method method, Class<A> type) {
        if (method == null) {
            return null;
        }
        A annotation = find(method, type);
        return annotation != null ? annotation : find(method.getDeclaringClass(), type);
    }
}
