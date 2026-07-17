package com.yzm.fireworks.security.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 权限校验注解：要求当前用户具备指定权限码。
 * <p>
 * 由 {@code PermissionAuthorizationManager} 读取，通过 Spring Security 的
 * {@code AuthorizationManagerBeforeMethodInterceptor} 执行（不是普通 AOP 切面），
 * 因此与 {@code @PreAuthorize} 共用同一条方法级授权链路。
 * <p>
 * 用法：
 * <pre>{@code
 * @RequirePermission("system:user:list")
 * public Result<?> page(...) { ... }
 *
 * // 任一权限即可
 * @RequirePermission(value = {"system:user:list", "system:user:edit"}, anyOf = true)
 * }</pre>
 * <p>
 * 权限码是字面量：框架不依赖业务枚举，也不校验码表——业务可自行决定用枚举常量、字符串常量还是
 * 字面量传参（要做启动期校验请在业务侧自行实现）。
 *
 * @author JYuan
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequirePermission {

    /**
     * 权限码，如 {@code system:user:list}
     */
    String[] value();

    /**
     * {@code true}：命中任意一个权限码即通过；{@code false}（默认）：必须全部具备
     */
    boolean anyOf() default false;

    /**
     * 是否对超管短路放行（默认 {@code true}）。
     * <p>超管判定读 {@code SecurityUser.superAdmin} 标记，框架不关心业务用什么角色码表示超管；
     * 若某接口要求超管也显式持有该权限，设为 {@code false}。
     */
    boolean superAdminBypass() default true;
}
