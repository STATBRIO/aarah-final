package com.aarah.backend.common.api;

import com.aarah.backend.debug.DebugSessionLog;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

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
        // #region agent log
        String bodyType = body == null ? "null" : body.getClass().getName();
        String requestPath = request.getURI().getPath();
        DebugSessionLog.log("A", "ApiResponseBodyAdvice:beforeBodyWrite", "response body advice invoked",
                DebugSessionLog.data("bodyType", bodyType, "path", requestPath, "converterType", selectedConverterType.getName()));
        // #endregion
        if (body == null) {
            return ApiResponse.success("Success", null);
        }
        if (body instanceof ApiResponse<?>) {
            return body;
        }
        if (body instanceof byte[] || body instanceof org.springframework.core.io.Resource) {
            // #region agent log
            DebugSessionLog.log("A", "ApiResponseBodyAdvice:beforeBodyWrite", "binary/resource body passthrough",
                    DebugSessionLog.data("bodyType", bodyType, "path", requestPath, "action", "passthrough"));
            // #endregion
            return body;
        }
        if (body instanceof StreamingResponseBody) {
            // #region agent log
            DebugSessionLog.log("A", "ApiResponseBodyAdvice:beforeBodyWrite", "StreamingResponseBody passthrough",
                    DebugSessionLog.data("path", requestPath, "action", "passthrough"));
            // #endregion
            return body;
        }
        if (response instanceof ServletServerHttpResponse servletResponse) {
            String contentType = servletResponse.getServletResponse().getContentType();
            if (contentType != null && contentType.toLowerCase().contains("text/csv")) {
                return body;
            }
        }
        Object wrapped = ApiResponse.success("Success", body);
        // #region agent log
        if (!(body instanceof ApiResponse<?>)) {
            DebugSessionLog.log("A", "ApiResponseBodyAdvice:beforeBodyWrite", "body wrapped as ApiResponse",
                    DebugSessionLog.data("originalBodyType", bodyType, "wrappedType", wrapped.getClass().getName(), "path", requestPath));
        }
        // #endregion
        return wrapped;
    }
}
