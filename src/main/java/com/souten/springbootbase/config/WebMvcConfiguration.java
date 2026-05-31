package com.souten.springbootbase.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import com.souten.springbootbase.common.config.JwtInterceptor;

import java.io.File;

@Configuration
public class WebMvcConfiguration implements WebMvcConfigurer {

    private static final Logger log = LoggerFactory.getLogger(WebMvcConfiguration.class);

    @Value("${app.cors.allowed-origins:http://localhost:5173,http://localhost:5174}")
    private String allowedOrigins;

    private final JwtInterceptor jwtInterceptor;
    private final RateLimitInterceptor rateLimitInterceptor;

    public WebMvcConfiguration(JwtInterceptor jwtInterceptor, RateLimitInterceptor rateLimitInterceptor) {
        this.jwtInterceptor = jwtInterceptor;
        this.rateLimitInterceptor = rateLimitInterceptor;
        log.info("[WebMvcConfig] 拦截器注入: jwtInterceptor={} rateLimitInterceptor={}",
                jwtInterceptor.getClass().getSimpleName(), rateLimitInterceptor.getClass().getSimpleName());
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        log.info("[WebMvcConfig] 注册拦截器: JwtInterceptor, RateLimitInterceptor");
        registry.addInterceptor(jwtInterceptor).addPathPatterns("/**");
        registry.addInterceptor(rateLimitInterceptor).addPathPatterns("/**");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns(allowedOrigins.split(","))
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .exposedHeaders("Content-Type")
                .allowCredentials(true)
                .maxAge(3600);
    }

    /**
     * 静态资源映射：上传的图片文件
     * 将 /uploads/** 映射到本地文件系统 upload-dir
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 上传目录：项目根目录下的 uploads 文件夹
        String uploadDir = System.getProperty("user.dir") + File.separator + "uploads";
        File dir = new File(uploadDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + uploadDir + File.separator);
    }
}
