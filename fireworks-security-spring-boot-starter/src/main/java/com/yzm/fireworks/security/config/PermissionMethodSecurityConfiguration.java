package com.yzm.fireworks.security.config;

import com.yzm.fireworks.security.annotation.RequirePermission;
import com.yzm.fireworks.security.authorization.PermissionAuthorizationManager;
import org.springframework.aop.Advisor;
import org.springframework.aop.ClassFilter;
import org.springframework.aop.MethodMatcher;
import org.springframework.aop.Pointcut;
import org.springframework.aop.support.ComposablePointcut;
import org.springframework.aop.support.annotation.AnnotationClassFilter;
import org.springframework.aop.support.annotation.AnnotationMethodMatcher;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;
import org.springframework.security.authorization.method.AuthorizationManagerBeforeMethodInterceptor;

/**
 * 权限注解（{@link RequirePermission}）的方法级授权配置。
 * <p>
 * 独立成配置类而不是直接写在 {@code FireworksSecurityAutoConfiguration} 里：授权链路与 Web 安全链无关，
 * 便于单独装配与测试（不依赖 Servlet 容器）。
 *
 * @author JYuan
 */
@Configuration(proxyBeanMethods = false)
public class PermissionMethodSecurityConfiguration {

    /**
     * 权限码授权管理器：比对注解权限码与当前用户 authorities，超管按 principal 上的标记短路。
     */
    @Bean
    @ConditionalOnMissingBean
    public PermissionAuthorizationManager permissionAuthorizationManager() {
        return new PermissionAuthorizationManager();
    }

    /**
     * 把 {@code @RequirePermission} 接入 Spring Security 的方法级授权链。
     * <p>声明为 {@link Advisor} 并标记基础设施角色，由 {@code @EnableMethodSecurity} 的代理创建器统一织入；
     * 不用普通 AOP 切面，避免绕开 {@code MethodSecurityInterceptor} 的拒绝语义（{@code AuthorizationDeniedException}）。
     * <p>切点同时匹配「方法上有注解」与「声明类上有注解」。
     * <p><b>不设置 order</b>：{@code AuthorizationManagerBeforeMethodInterceptor} 构造器默认取
     * {@code AuthorizationInterceptorsOrder.FIRST}（{@code Integer.MIN_VALUE}），已经早于
     * {@code PRE_AUTHORIZE(200)} / {@code SECURED(300)}，权限点校验天然最先执行（Fast-Fail），
     * 不需要再用 {@code PRE_AUTHORIZE.getOrder() - 10} 这类相对偏移。
     */
    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    @ConditionalOnMissingBean(name = "requirePermissionAdvisor")
    public Advisor requirePermissionAdvisor(
            @Qualifier("permissionAuthorizationManager") PermissionAuthorizationManager manager) {
        ComposablePointcut methodLevel = new ComposablePointcut(ClassFilter.TRUE,
                new AnnotationMethodMatcher(RequirePermission.class, true));
        ComposablePointcut classLevel = new ComposablePointcut(
                new AnnotationClassFilter(RequirePermission.class, true), MethodMatcher.TRUE);
        Pointcut pointcut = methodLevel.union(classLevel);
        return new AuthorizationManagerBeforeMethodInterceptor(pointcut, manager);
    }
}
