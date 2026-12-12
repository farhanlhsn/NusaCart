package com.TryCatch.NusaCart.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AppProperties appProperties;

    public WebConfig(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    //tambhahin param path disini
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Mengekspos direktori upload sebagai resource yang dapat diakses
        Path uploadPath = Paths.get(appProperties.getUpload().getDir());
        String uploadAbsolutePath = uploadPath.toFile().getAbsolutePath();
        
        // Handler untuk semua subdirektori uploads
        registry.addResourceHandler("/uploads/**") 
                .addResourceLocations("file:" + uploadAbsolutePath + "/")
                .setCachePeriod(3600); // Cache selama 1 jam 
    }
}
