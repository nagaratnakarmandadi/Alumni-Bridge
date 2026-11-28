package com.yaswanth.Alumni_Bridge.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Autowired
    private AuthInterceptor authInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns("/", "/login", "/register", "/forgot-password", "/reset-password", "/verify-email", "/logout", "/error", "/actuator/**", "/css/**", "/js/**", "/images/**", "/robots.txt", "/sitemap.xml", "/google*.html");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Narrowly scoped single-segment mapping for root-level profile images
        // Excludes /uploads/resumes/** and nested paths from static resource serving
        registry.addResourceHandler("/uploads/*")
                .addResourceLocations("file:./uploads/", "file:./Alumni-Bridge/uploads/");

        // Dedicated image assets mapping
        registry.addResourceHandler("/uploads/images/**")
                .addResourceLocations("file:./uploads/images/", "file:./Alumni-Bridge/uploads/images/", "classpath:/static/images/");

        // Standard images mapping
        registry.addResourceHandler("/images/**")
                .addResourceLocations("classpath:/static/images/", "file:./uploads/images/", "file:./Alumni-Bridge/uploads/images/");

        // Catch-all strictly for static and public classpath resources (excludes uploads directory)
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/", "classpath:/public/");
    }
}
