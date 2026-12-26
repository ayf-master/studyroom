package edu.zjut.studyroom.common.config;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static edu.zjut.studyroom.common.constant.CommonConstants.HEADER_USER_ID;
import static edu.zjut.studyroom.common.constant.CommonConstants.HEADER_USER_ROLE;

/**
 * Feign 调用拦截器：服务 A 通过 Feign 调服务 B 时，自动把当前请求里的
 * 用户身份请求头（X-User-Id、X-User-Role）透传给下游，下游不用每个接口手动传。
 *
 * 用 @ConditionalOnClass 保护：只有类路径里存在 Feign（feign.RequestInterceptor）
 * 时才注册这个 Bean，避免没有引入 OpenFeign 的服务（notify-service、user-service、
 * gateway-service）因为缺少 feign 依赖而启动报错。
 */
@Component
@ConditionalOnClass(name = "feign.RequestInterceptor")
public class FeignAuthInterceptor implements RequestInterceptor {

    @Override
    public void apply(RequestTemplate template) {
        // 不在 HTTP 请求上下文里（定时任务、异步线程发起的 Feign 调用）时跳过
        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return;
        }
        String userId = attrs.getRequest().getHeader(HEADER_USER_ID);
        if (userId != null && !userId.isBlank()) {
            template.header(HEADER_USER_ID, userId);
        }
        String role = attrs.getRequest().getHeader(HEADER_USER_ROLE);
        if (role != null && !role.isBlank()) {
            template.header(HEADER_USER_ROLE, role);
        }
    }
}
