package com.neighbus.config;

import java.util.HashMap;
import java.util.Map;

import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.boot.web.servlet.error.DefaultErrorAttributes;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.WebRequest;

import jakarta.servlet.RequestDispatcher;

/**
 * 처리되지 않은 모든 오류의 공통 응답. API는 {status: 0, message} JSON, 페이지는 templates/error.html.
 * 컨트롤러 밖(Security 필터의 403 등)에서 난 오류도 처리하려고 @ExceptionHandler 대신 사용.
 */
@Component
public class GlobalErrorAttributes extends DefaultErrorAttributes {

    @Override
    public Map<String, Object> getErrorAttributes(WebRequest request, ErrorAttributeOptions options) {
        Integer code = (Integer) request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE, RequestAttributes.SCOPE_REQUEST);
        Map<String, Object> body = new HashMap<>();
        body.put("status", 0);
        body.put("message", messageFor(code == null ? 500 : code));
        return body;
    }

    private String messageFor(int code) {
        return switch (code) {
            case 400 -> "잘못된 요청입니다.";
            case 403 -> "접근 권한이 없습니다.";
            case 404 -> "요청하신 내용을 찾을 수 없습니다.";
            default -> code < 500 ? "요청을 처리할 수 없습니다." : "서버 오류가 발생했습니다. 잠시 후 다시 시도해주세요.";
        };
    }
}
