package com.acmebank.onboarding.api;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ApiVersion annotation")
class ApiVersionTest {

    @ApiVersion(1)
    static class V1Controller {}

    @ApiVersion(2)
    static class V2Controller {}

    @ApiVersion
    static class DefaultVersionController {}

    @Test
    @DisplayName("value_explicitVersion1_returns1")
    void value_explicitVersion1_returns1() {
        ApiVersion annotation = V1Controller.class.getAnnotation(ApiVersion.class);

        assertThat(annotation).isNotNull();
        assertThat(annotation.value()).isEqualTo(1);
    }

    @Test
    @DisplayName("value_explicitVersion2_returns2")
    void value_explicitVersion2_returns2() {
        ApiVersion annotation = V2Controller.class.getAnnotation(ApiVersion.class);

        assertThat(annotation).isNotNull();
        assertThat(annotation.value()).isEqualTo(2);
    }

    @Test
    @DisplayName("value_defaultVersion_returns1")
    void value_defaultVersion_returns1() {
        ApiVersion annotation = DefaultVersionController.class.getAnnotation(ApiVersion.class);

        assertThat(annotation).isNotNull();
        assertThat(annotation.value()).isEqualTo(1);
    }

    @Test
    @DisplayName("annotation_isRetainedAtRuntime")
    void annotation_isRetainedAtRuntime() {
        assertThat(V1Controller.class.isAnnotationPresent(ApiVersion.class)).isTrue();
    }
}
