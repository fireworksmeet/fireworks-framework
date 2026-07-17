package com.yzm.fireworks.security.authorization;

import com.yzm.fireworks.common.util.AnnotationUtil;
import com.yzm.fireworks.security.annotation.RequirePermission;
import com.yzm.fireworks.security.context.SecurityUser;
import org.aopalliance.intercept.MethodInvocation;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import java.util.Arrays;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * {@link RequirePermission} 的授权管理器：把注解上的权限码与当前用户的 authorities 做比对。
 * <p>
 * 超管不走权限码：直接读 {@link SecurityUser#superAdmin()}，框架不关心业务用哪个字符串表示超管。
 * <p>
 * 与 Spring Security 内置的管理器一致：注解不存在时返回 {@code null}（弃权），
 * 由其它拦截器决定；未认证直接拒绝。
 * <p>
 * Spring Security 6.4 起以 {@link #authorize(Supplier, MethodInvocation)} 为入口，
 * {@code check} 已废弃，因此这里只保留一个空的 {@code check} 满足接口契约。
 *
 * @author JYuan
 */
public class PermissionAuthorizationManager implements AuthorizationManager<MethodInvocation> {

    @Override
    public AuthorizationResult authorize(Supplier<Authentication> authentication, MethodInvocation invocation) {
        RequirePermission annotation = findAnnotation(invocation);
        if (annotation == null) {
            return null;
        }
        Authentication current = authentication.get();
        if (current == null || !current.isAuthenticated()) {
            return new AuthorizationDecision(false);
        }
        if (annotation.superAdminBypass() && isSuperAdmin(current)) {
            return new AuthorizationDecision(true);
        }

        String[] required = annotation.value();
        if (required.length == 0) {
            return new AuthorizationDecision(false);
        }
        Set<String> authorities = current.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        boolean granted = annotation.anyOf()
                ? Arrays.stream(required).anyMatch(authorities::contains)
                : Arrays.stream(required).allMatch(authorities::contains);
        return new AuthorizationDecision(granted);
    }

    /**
     * 空实现：仅用于满足接口契约。
     *
     * @deprecated Spring Security 6.4 起统一走 {@link #authorize(Supplier, MethodInvocation)}，
     * 框架内不会调用本方法；返回 {@code null} 表示"未给出决定"。
     */
    @Deprecated
    @Override
    public AuthorizationDecision check(Supplier<Authentication> authentication, MethodInvocation invocation) {
        return null;
    }

    /**
     * 超管判定只依赖认证上下文里的 {@link SecurityUser} 标记，不比对任何角色码或 authority 名。
     */
    private boolean isSuperAdmin(Authentication authentication) {
        return authentication.getPrincipal() instanceof SecurityUser user && user.superAdmin();
    }

    /**
     * 方法级注解优先，其次看声明类上的注解（支持类级统一声明）。
     */
    private RequirePermission findAnnotation(MethodInvocation invocation) {
        return AnnotationUtil.findOnMethodOrClass(invocation.getMethod(), RequirePermission.class);
    }
}
