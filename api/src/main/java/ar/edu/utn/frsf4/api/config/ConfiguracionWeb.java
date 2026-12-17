package ar.edu.utn.frsf4.api.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ConfiguracionWeb implements WebMvcConfigurer {

    private final InterceptorSesion interceptorSesion;

    public ConfiguracionWeb(InterceptorSesion interceptorSesion) {
        this.interceptorSesion = interceptorSesion;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Libre: el login aún no tiene token y logout/sesion lo validan solos.
        registry.addInterceptor(interceptorSesion)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/**");
    }
}
