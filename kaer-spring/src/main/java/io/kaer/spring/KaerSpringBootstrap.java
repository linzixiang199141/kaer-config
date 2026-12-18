package io.kaer.spring;

import io.kaer.client.DirectEndpoints;
import io.kaer.client.EndpointLoadBalancers;
import io.kaer.client.KaerClient;
import java.nio.file.Paths;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.BeanInitializationException;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.Ordered;
import org.springframework.core.PriorityOrdered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.PropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.util.StringUtils;

/** 普通 Spring 的启动适配器。在业务 Bean 实例化前准备配置，并随当前上下文销毁所持有的资源。 */
final class KaerSpringBootstrap implements BeanFactoryPostProcessor, ApplicationContextAware, PriorityOrdered, DisposableBean {
    private ConfigurableApplicationContext context;
    private KaerClient client;
    /** 仅清理由本适配器添加的属性源，避免误删同名的外部配置。 */
    private KaerSpringSources sources;

    @Override
    public void setApplicationContext(ApplicationContext context) {
        this.context = (ConfigurableApplicationContext) context;
    }

    /** 让后续按一般顺序执行的占位符处理器能看到已加载的远端属性。 */
    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory factory) throws BeansException {
        ConfigurableEnvironment env = context.getEnvironment();
        String property = "kaer.data-set-ids";
        String[] dataSetIds = StringUtils.trimArrayElements(
                StringUtils.commaDelimitedListToStringArray(env.getRequiredProperty(property)));
        if (dataSetIds.length == 0) throw new BeanInitializationException(property + " is empty");
        String precedence = env.getProperty("kaer.property-precedence", "local-first");
        if (!"local-first".equals(precedence) && !"kaer-first".equals(precedence))
            throw new BeanInitializationException("Expected local-first or kaer-first for kaer.property-precedence");
        try {
            client = new KaerClient(new DirectEndpoints(env.getRequiredProperty("kaer.endpoints"), env.getProperty("kaer.local-zone", "")),
                    env.getRequiredProperty("kaer.token"), env.getRequiredProperty("kaer.instance"),
                    env.getProperty("kaer.tls", Boolean.class, true),
                    Paths.get(env.getProperty("kaer.cache-dir", ".kaer-cache")),
                    EndpointLoadBalancers.named(env.getProperty("kaer.load-balancer","random")),
                    env.getProperty("kaer.cache-scope", ""));
            sources = new KaerSpringSources(client, dataSetIds);
            MutablePropertySources properties = env.getPropertySources();
            for (PropertySource<?> source : sources.getPropertySources()) {
                if (properties.contains(source.getName()))
                    throw new IllegalArgumentException("Kaer property source already registered: " + source.getName());
            }
            sources.start(env.getProperty("kaer.startup-timeout-ms", Long.class, 5000L),
                    env.getProperty("kaer.cache-max-age-ms", Long.class, 0L));

            // 优先模式将远端源插在系统环境之后；逐次移动锚点，保留多个配置集的声明顺序。
            String anchor = StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME;
            for (PropertySource<?> source : sources.getPropertySources()) {
                if ("kaer-first".equals(precedence)) {
                    if (properties.contains(anchor)) properties.addAfter(anchor, source);
                    else properties.addFirst(source);
                    anchor = source.getName();
                } else {
                    properties.addLast(source);
                }
            }
            sources.attach(context);
        } catch (Exception failure) {
            destroy();
            if (failure instanceof InterruptedException) Thread.currentThread().interrupt();
            throw new BeanInitializationException("Could not start Kaer in Spring context", failure);
        }
    }

    /** 正常关闭或后续 Bean 初始化失败时释放连接及属性源；启动过程自身失败也调用此路径。 */
    @Override
    public void destroy() {
        if (client != null) client.close();
        if (sources == null) return;
        MutablePropertySources properties = context.getEnvironment().getPropertySources();
        for (PropertySource<?> source : sources.getPropertySources()) {
            if (properties.get(source.getName()) == source) properties.remove(source.getName());
        }
    }
}
