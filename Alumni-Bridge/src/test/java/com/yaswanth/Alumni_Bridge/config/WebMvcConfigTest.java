package com.yaswanth.Alumni_Bridge.config;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockServletContext;
import org.springframework.web.context.support.GenericWebApplicationContext;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;

public class WebMvcConfigTest {

    private WebMvcConfig webMvcConfig;
    private ResourceHandlerRegistry registry;

    @BeforeEach
    void setUp() {
        webMvcConfig = new WebMvcConfig();
        GenericWebApplicationContext context = new GenericWebApplicationContext();
        MockServletContext servletContext = new MockServletContext();
        context.setServletContext(servletContext);
        context.refresh();
        registry = new ResourceHandlerRegistry(context, servletContext);
        webMvcConfig.addResourceHandlers(registry);
    }

    @Test
    void testResourceHandlers_NarrowUploadMappingsConfigured() {
        // Root profile image single segment pattern must be registered
        assertTrue(registry.hasMappingForPattern("/uploads/*"), "Single-segment /uploads/* pattern must be registered");

        // Dedicated image assets must be registered
        assertTrue(registry.hasMappingForPattern("/uploads/images/**"), "Image assets /uploads/images/** must be registered");
        assertTrue(registry.hasMappingForPattern("/images/**"), "/images/** must be registered");
        assertTrue(registry.hasMappingForPattern("/**"), "Classpath catch-all /** must be registered");

        // Critical: Broad /uploads/** must NOT be registered to prevent exposing resumes/
        assertFalse(registry.hasMappingForPattern("/uploads/**"), "Broad /uploads/** must NOT be registered");
        assertFalse(registry.hasMappingForPattern("/uploads/resumes/**"), "Resumes must NOT have static resource handler");
    }
}
