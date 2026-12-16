package com.yzm.fireworks.security.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import com.yzm.fireworks.api.Result;
import com.yzm.fireworks.common.enums.ExceptionStatus;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 认证 / 授权失败的统一响应写出器。
 *
 * <p>401、403、500 三处（EntryPoint、AccessDeniedHandler、认证过滤器内部错误）都委托给它，
 * 避免各自的 JSON 格式与状态码漂移。
 *
 * <p><b>复用容器全局 {@code ObjectMapper}</b>：与其他响应输出路径（MVC 消息转换器、
 * {@code ResultErrorAttributes}）保持同一套序列化配置，避免 401/403/500 的 JSON 与业务响应漂移。
 * 全局配置的唯一出处是 {@code CommonAutoConfiguration}（含 {@code NON_NULL} 等），
 * 业务不得自定义全局 Jackson 配置（见 docs/conventions/api.md §7.1）。
 * 构造期派生并缓存不可变的 {@link ObjectWriter}，避免每次请求重复创建。
 *
 * @author JYuan
 */
@Slf4j
public class SecurityErrorWriter {

    private final ObjectWriter writer;

    public SecurityErrorWriter(ObjectMapper objectMapper) {
        this.writer = objectMapper.writerFor(Result.class);
    }

    /**
     * 写出统一 JSON 响应。
     *
     * @param response   当前响应，不为 {@code null}
     * @param httpStatus HTTP 状态码（401 / 403 / 500）
     * @param error      业务错误码与消息
     */
    public void write(HttpServletResponse response, int httpStatus, ExceptionStatus error) {
        try {
            response.setStatus(httpStatus);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write(writer.writeValueAsString(Result.error(error)));
        } catch (IOException e) {
            // 响应已提交（客户端断开等）时不再抛出，避免污染请求处理线程
            log.error("写出认证失败响应出错, status={}", httpStatus, e);
        }
    }
}
