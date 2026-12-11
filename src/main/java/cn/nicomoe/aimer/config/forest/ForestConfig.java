package cn.nicomoe.aimer.config.forest;

import com.dtflys.forest.converter.json.ForestJacksonConverter;
import com.dtflys.forest.springboot.annotation.ForestScan;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Forest 客户端扫描配置
 */
@Configuration
@ForestScan(basePackages = {
        "cn.nicomoe.aimer.business.study.client",
        "cn.nicomoe.aimer.business.notify.client"
})
public class ForestConfig {

    @Bean
    public ForestJacksonConverter forestJacksonConverter() {
        ForestJacksonConverter converter = new ForestJacksonConverter();
        converter.getMapper().registerModule(new JavaTimeModule());
        converter.getMapper().disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return converter;
    }
}
