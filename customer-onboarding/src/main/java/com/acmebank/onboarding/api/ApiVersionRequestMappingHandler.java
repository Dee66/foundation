package com.acmebank.onboarding.api;

import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.lang.reflect.Method;

/**
 * Handler mapping that prepends /api/v{version} to @ApiVersion-annotated controllers.
 */
public class ApiVersionRequestMappingHandler extends RequestMappingHandlerMapping {

    private static final String VERSION_PREFIX_TEMPLATE = "/api/v%d";

    @Override
    protected RequestMappingInfo getMappingForMethod(Method method, Class<?> handlerType) {
        RequestMappingInfo mappingInfo = super.getMappingForMethod(method, handlerType);

        if (mappingInfo == null) {
            return null;
        }

        ApiVersion apiVersion = AnnotationUtils.findAnnotation(handlerType, ApiVersion.class);
        if (apiVersion != null) {
            String prefix = String.format(VERSION_PREFIX_TEMPLATE, apiVersion.value());
            RequestMappingInfo versionPrefix = RequestMappingInfo
                    .paths(prefix)
                    .build();
            return versionPrefix.combine(mappingInfo);
        }

        return mappingInfo;
    }
}
