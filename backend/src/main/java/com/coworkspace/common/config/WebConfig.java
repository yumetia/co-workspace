package com.coworkspace.common.config;

import com.coworkspace.user.PhotoStorageService;
import java.time.Duration;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Sert les photos de profil enregistrées par {@link PhotoStorageService}. */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final PhotoStorageService photoStorageService;

    public WebConfig(PhotoStorageService photoStorageService) {
        this.photoStorageService = photoStorageService;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = photoStorageService.directory().toUri().toString();
        registry.addResourceHandler(PhotoStorageService.PUBLIC_URL_PREFIX + "**")
                .addResourceLocations(location.endsWith("/") ? location : location + "/")
                // Le nom change à chaque nouvelle photo : le fichier peut être mis en cache longtemps
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(30)));
    }
}
