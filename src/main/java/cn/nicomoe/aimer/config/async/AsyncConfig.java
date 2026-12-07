package cn.nicomoe.aimer.config.async;

import cn.nicomoe.aimer.util.GsonUtils;
import com.alibaba.ttl.TtlRunnable;
import lombok.extern.slf4j.Slf4j;
import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * 开启异步事件监听与定时任务
 */
@Slf4j
@EnableAsync
@EnableScheduling
@Configuration
public class AsyncConfig implements AsyncConfigurer {

    /**
     * 全局共享线程池：{@code @Async} 默认执行器，也是 {@code TaskExecutor} 注入的首选。 队列满时由调用线程执行，形成背压而非丢弃任务。
     * <p>
     * 通过 {@link TtlRunnable} 装饰任务，使提交任务时的 ThreadLocal（含 {@code TransmittableThreadLocal}）上下文能够传递到线程池工作线程。
     */
    @Bean(value = "taskExecutor")
    public ThreadPoolTaskExecutor taskExecutor() {
        int corePoolSize = Runtime.getRuntime().availableProcessors() + 1;
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(corePoolSize);
        executor.setMaxPoolSize(corePoolSize * 2);
        executor.setQueueCapacity(200);
        executor.setKeepAliveSeconds(60);
        executor.setThreadNamePrefix("aimer-task-");
        executor.setAllowCoreThreadTimeOut(true);
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setTaskDecorator(TtlRunnable::get);
        return executor;
    }

    /**
     * 异步任务未捕获异常统一记录，避免异常被静默吞掉。
     */
    @Override
    public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
        return (throwable, method, params) ->
                log.error("异步任务执行异常，method={}，params={}", method.getName(), GsonUtils.toJson(params), throwable);
    }
}
