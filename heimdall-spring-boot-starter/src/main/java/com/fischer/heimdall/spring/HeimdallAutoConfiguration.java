package com.fischer.heimdall.spring;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackages;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

/** Heimdall for Spring MVC, on only with heimdall.enabled=true (it shows the JVM's internals). */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnBooleanProperty(name = "heimdall.enabled")
@EnableConfigurationProperties(HeimdallProperties.class)
@EnableWebSocket
public class HeimdallAutoConfiguration implements WebMvcConfigurer, WebSocketConfigurer {

    private final LiveSocketHandler live;

    HeimdallAutoConfiguration(LiveSocketHandler live) {
        this.live = live;
    }

    @Bean
    static HeimdallState heimdallState(HeimdallProperties properties) {
        return new HeimdallState(properties);
    }

    @Bean
    static SpringTraceContext heimdallTraceContext() {
        return new SpringTraceContext();
    }

    @Bean
    static LiveSocketHandler heimdallLiveSocket(HeimdallState state, JsonMapper mapper) {
        return new LiveSocketHandler(state, mapper);
    }

    @Bean
    static HeimdallCollector heimdallCollector(HeimdallState state, LiveSocketHandler live, HeimdallProperties properties) {
        return new HeimdallCollector(state, live, properties);
    }

    @Bean
    static HeimdallGuardFilter heimdallGuardFilter(HeimdallProperties properties) {
        return new HeimdallGuardFilter(properties);
    }

    @Bean
    FilterRegistrationBean<HeimdallGuardFilter> heimdallGuardRegistration(HeimdallGuardFilter filter) {
        FilterRegistrationBean<HeimdallGuardFilter> bean = new FilterRegistrationBean<>(filter);
        bean.addUrlPatterns("/heimdall/*");
        bean.setDispatcherTypes(DispatcherType.REQUEST);
        bean.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return bean;
    }

    @Bean
    FilterRegistrationBean<HeimdallTraceFilter> heimdallTraceRegistration(HeimdallState state, SpringTraceContext context,
                                                                        HeimdallProperties properties) {
        FilterRegistrationBean<HeimdallTraceFilter> bean = new FilterRegistrationBean<>(new HeimdallTraceFilter(state, context, properties));
        bean.setOrder(Ordered.HIGHEST_PRECEDENCE + 20);
        return bean;
    }

    /** The application's own packages (where its @SpringBootApplication is) unless heimdall.tracing.packages says. */
    @Bean
    static HeimdallApiController heimdallApiController(HeimdallState state, HeimdallGuardFilter guard, HeimdallProperties properties,
                                                      ConfigurableListableBeanFactory beans) {
        return new HeimdallApiController(state, guard, properties, beans, packages(properties, beans));
    }

    static List<String> packages(HeimdallProperties properties, ConfigurableListableBeanFactory beans) {
        if (!properties.getTracing().getPackages().isEmpty()) return properties.getTracing().getPackages();
        return AutoConfigurationPackages.has(beans) ? AutoConfigurationPackages.get(beans) : List.of();
    }

    @Bean
    @ConditionalOnClass(name = "org.aspectj.lang.ProceedingJoinPoint")
    static MethodStatsAspect heimdallMethodStats(HeimdallState state, SpringTraceContext context, HeimdallProperties properties,
                                                 ConfigurableListableBeanFactory beans) {
        return new MethodStatsAspect(state, context, packages(properties, beans));
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(live, "/heimdall/ws/live");
    }

    /** The dashboard is a single page: /heimdall and /heimdall/ show its index. */
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/heimdall").setViewName("forward:/heimdall/index.html");
        registry.addViewController("/heimdall/").setViewName("forward:/heimdall/index.html");
    }
}
