package com.aarah.backend.common.api;

import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * Wraps successful controller responses into {@link ApiResponse}.
 */
@ControllerAdvice
public class ApiResponseBodyAdvice implements ResponseBodyAdvice<Object> {

    /**
     * Enables wrapping for all controller responses.
     *
     * @param returnType return type metadata
     * @param converterType converter type
     * @return true for all responses
     */
    @Override
    public boolean supports(MethodParameter returnType, Class converterType) {
        if (returnType.getContainingClass().isAnnotationPresent(SkipApiResponseWrapper.class)) {
            return false;
        }
        if (returnType.hasMethodAnnotation(SkipApiResponseWrapper.class)) {
            return false;
        }
        return true;
    }

    /**
     * Wraps non-ApiResponse payloads in the standard success envelope.
     *
     * @param body response body
     * @param returnType method return type
     * @param selectedContentType content type
     * @param selectedConverterType converter type
     * @param request request
     * @param response response
     * @return wrapped body
     */
    @Override
    public Object beforeBodyWrite(Object body,
                                  MethodParameter returnType,
                                  MediaType selectedContentType,
                                  Class selectedConverterType,
                                  ServerHttpRequest request,
                                  ServerHttpResponse response) {
        if (body == null) {
            return ApiResponse.success("Success", null);
        }
        if (body instanceof ApiResponse<?>) {
            return body;
        }
        if (body instanceof byte[] || body instanceof org.springframework.core.io.Resource) {
            return body;
        }
        if (response instanceof ServletServerHttpResponse servletResponse) {
            String contentType = servletResponse.getServletResponse().getContentType();
            if (contentType != null && contentType.toLowerCase().contains("text/csv")) {
                return body;
            }
        }
        return ApiResponse.success("Success", body);
    }
}
