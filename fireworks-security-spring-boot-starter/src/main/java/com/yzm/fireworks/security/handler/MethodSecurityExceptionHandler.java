package com.yzm.fireworks.security.handler;

import com.yzm.fireworks.api.Result;
import com.yzm.fireworks.common.enums.CommonExceptionStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 方法级鉴权异常处理器。
 *
 * <p>{@code RestAccessDeniedHandler} 负责 Spring Security 过滤器链中的 403；但
 * {@code @PreAuthorize} / {@code @RequirePermission} 在 Controller 方法调用阶段抛出的
 * {@link AuthorizationDeniedException} 会先进入 MVC 异常解析链，必须在这里兜住，
 * 否则会被全局 {@code Exception} 处理器误判为 500。
 *
 * <p><b>级别为 DEBUG</b>：403 是后台系统的常态（点到无权限菜单、UI 未隐藏按钮），
 * 与过滤器链中的 {@code RestAccessDeniedHandler} 保持同一口径。
 *
 * @author JYuan
 */
@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class MethodSecurityExceptionHandler {

    @ExceptionHandler(AuthorizationDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Result<?> handleAuthorizationDeniedException(AuthorizationDeniedException e) {
        log.debug("方法级鉴权拒绝: {}", e.getMessage());
        return Result.error(CommonExceptionStatus.FORBIDDEN);
    }
}
