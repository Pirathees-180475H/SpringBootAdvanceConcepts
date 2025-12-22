package com.advance.springboot.configs;

import com.advance.springboot.interceptors.CustomHttpInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

//@Configuration //Inteceptes OFF Temprory
public class WebMvcConfiguration implements WebMvcConfigurer {

    private final CustomHttpInterceptor customHttpInteceptor;

    public WebMvcConfiguration(CustomHttpInterceptor customHttpInteceptor) {
        this.customHttpInteceptor = customHttpInteceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry){
        //we can register more than one Interceptor , it will act as chain
        registry.addInterceptor(customHttpInteceptor).addPathPatterns("/**").excludePathPatterns("/name")
                .excludePathPatterns("/comments/**").excludePathPatterns("/auth/**");

    }
}
