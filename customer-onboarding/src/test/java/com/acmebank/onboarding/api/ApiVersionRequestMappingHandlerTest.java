package com.acmebank.onboarding.api;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;

@DisplayName("ApiVersionRequestMappingHandler")
class ApiVersionRequestMappingHandlerTest {

    private ApiVersionRequestMappingHandler handlerMapping;

    @BeforeEach
    void setUp() {
        handlerMapping = new ApiVersionRequestMappingHandler();
    }

    @Nested
    @DisplayName("getMappingForMethod")
    class GetMappingForMethodTests {

        @Test
        @DisplayName("with @ApiVersion(1) prepends /api/v1 prefix")
        void getMappingForMethod_withApiVersion1_prependsV1Prefix() throws Exception {
            Method method = V1Controller.class.getMethod("getResource");

            RequestMappingInfo result =
                    handlerMapping.getMappingForMethod(method, V1Controller.class);

            assertThat(result).isNotNull();
            assertThat(result.getPatternValues()).anyMatch(p -> p.contains("/api/v1/resources"));
        }

        @Test
        @DisplayName("with @ApiVersion(2) prepends /api/v2 prefix")
        void getMappingForMethod_withApiVersion2_prependsV2Prefix() throws Exception {
            Method method = V2Controller.class.getMethod("getResource");

            RequestMappingInfo result =
                    handlerMapping.getMappingForMethod(method, V2Controller.class);

            assertThat(result).isNotNull();
            assertThat(result.getPatternValues()).anyMatch(p -> p.contains("/api/v2/resources"));
        }

        @Test
        @DisplayName("without @ApiVersion returns original mapping unchanged")
        void getMappingForMethod_withoutApiVersion_returnsOriginalMapping() throws Exception {
            Method method = NoVersionController.class.getMethod("getResource");

            RequestMappingInfo result =
                    handlerMapping.getMappingForMethod(method, NoVersionController.class);

            assertThat(result).isNotNull();
            assertThat(result.getPatternValues()).anyMatch(p -> p.equals("/resources"));
            assertThat(result.getPatternValues()).noneMatch(p -> p.contains("/api/v"));
        }

        @Test
        @DisplayName("non-handler method returns null")
        void getMappingForMethod_nonHandlerMethod_returnsNull() throws Exception {
            Method method = V1Controller.class.getMethod("toString");

            RequestMappingInfo result =
                    handlerMapping.getMappingForMethod(method, V1Controller.class);

            assertThat(result).isNull();
        }

        @Test
        @DisplayName("default @ApiVersion uses version 1")
        void getMappingForMethod_defaultApiVersion_usesVersion1() throws Exception {
            Method method = DefaultVersionController.class.getMethod("getResource");

            RequestMappingInfo result =
                    handlerMapping.getMappingForMethod(method, DefaultVersionController.class);

            assertThat(result).isNotNull();
            assertThat(result.getPatternValues()).anyMatch(p -> p.contains("/api/v1/resources"));
        }
    }

    // --- Test controllers (no @RestController to avoid component scan conflicts) ---

    @ApiVersion(1)
    @RequestMapping("/resources")
    static class V1Controller {
        @GetMapping
        public String getResource() {
            return "v1";
        }
    }

    @ApiVersion(2)
    @RequestMapping("/resources")
    static class V2Controller {
        @GetMapping
        public String getResource() {
            return "v2";
        }
    }

    @RequestMapping("/resources")
    static class NoVersionController {
        @GetMapping
        public String getResource() {
            return "no-version";
        }
    }

    @ApiVersion // default value = 1
    @RequestMapping("/resources")
    static class DefaultVersionController {
        @GetMapping
        public String getResource() {
            return "default";
        }
    }
}
