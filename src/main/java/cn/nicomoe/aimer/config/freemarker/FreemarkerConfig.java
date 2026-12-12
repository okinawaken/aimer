package cn.nicomoe.aimer.config.freemarker;

import freemarker.template.TemplateExceptionHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import xyz.erupt.tpl.engine.FreemarkerEngine;

/**
 * 提示词模板使用的 Erupt FreeMarker 引擎。
 */
@Configuration(proxyBeanMethods = false)
public class FreemarkerConfig {

    /**
     * 模板渲染失败时直接抛异常，避免向模型输出残缺提示词。
     */
    @Bean
    public FreemarkerEngine templateEngine() {
        FreemarkerEngine engine = new FreemarkerEngine();
        freemarker.template.Configuration configuration = engine.init();
        configuration.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
        configuration.setLogTemplateExceptions(false);
        engine.setEngine(configuration);
        return engine;
    }
}
