package cn.nicomoe.aimer.config.gson;

import cn.nicomoe.aimer.config.gson.initializing.GsonConverterSmartInitializingSingleton;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter;

@Configuration
public class GsonConfig {

    @Bean
    public GsonConverterSmartInitializingSingleton gsonConverterCustomizer(RequestMappingHandlerAdapter requestMappingHandlerAdapter) {
        return new GsonConverterSmartInitializingSingleton(requestMappingHandlerAdapter);
    }
}
