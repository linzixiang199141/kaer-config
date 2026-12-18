package io.kaer.spring;

import io.kaer.core.listener.KaerConfigChangedEvent;
import io.kaer.spring.binding.KaerBindingConfiguration;
import java.util.*;
import org.junit.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import static org.junit.Assert.*;

public class KaerRefreshBridgeTest {
    @Test public void rejectsDuplicateSubscriptionsBeforeOpeningAClient() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            Map<String,Object> config = new HashMap<>();
            config.put("kaer.data-set-ids", "order, limits");
            config.put("kaer.optional-data-set-ids", " order ");
            context.getEnvironment().getPropertySources().addLast(
                    new org.springframework.core.env.MapPropertySource("config", config));
            KaerSpringBootstrap bootstrap = new KaerSpringBootstrap();
            bootstrap.setApplicationContext(context);
            Exception error = assertThrows(org.springframework.beans.factory.BeanInitializationException.class,
                    () -> bootstrap.postProcessBeanFactory(context.getBeanFactory()));
            assertTrue(error.getMessage().contains("kaer.optional-data-set-ids: order"));
            assertFalse(context.getEnvironment().getPropertySources().contains("kaer:order"));
        }
    }

    @Test public void failedRequiredStartupRemovesOnlyItsOwnSources() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            Map<String,Object> config = new HashMap<>();
            config.put("kaer.data-set-ids", "order");
            config.put("kaer.endpoints", "127.0.0.1:1");
            config.put("kaer.token", "test");
            config.put("kaer.instance", "test");
            config.put("kaer.tls", false);
            config.put("kaer.startup-timeout-ms", 50);
            org.springframework.core.env.MapPropertySource local =
                    new org.springframework.core.env.MapPropertySource("deployment", config);
            context.getEnvironment().getPropertySources().addLast(local);
            KaerSpringBootstrap bootstrap = new KaerSpringBootstrap();
            bootstrap.setApplicationContext(context);
            Exception failure = assertThrows(org.springframework.beans.factory.BeanInitializationException.class,
                    () -> bootstrap.postProcessBeanFactory(context.getBeanFactory()));
            assertTrue(failure.getCause() instanceof java.util.concurrent.TimeoutException);
            assertFalse(context.getEnvironment().getPropertySources().contains("kaer:order"));
            assertSame(local, context.getEnvironment().getPropertySources().get("deployment"));
        }
    }

    @Test public void deliversNetChangesQueuedBeforeSpringIsReady() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            List<io.kaer.spring.KaerConfigChangedEvent> received = new ArrayList<>();
            context.register(KaerBindingConfiguration.class);
            context.addApplicationListener((io.kaer.spring.KaerConfigChangedEvent event) -> received.add(event));
            KaerRefreshBridge bridge = new KaerRefreshBridge();
            bridge.attach(context);
            Map<String, String> first = Collections.singletonMap("timeout", "3");
            Map<String, String> middle = new HashMap<>();
            middle.put("timeout", "5");
            middle.put("temporary", "");
            Map<String, String> last = Collections.singletonMap("timeout", "8");
            bridge.changed(KaerConfigChangedEvent.between("order", first, middle));
            bridge.changed(KaerConfigChangedEvent.between("order", middle, last));
            context.refresh();
            assertEquals(1, received.size());
            io.kaer.spring.KaerConfigChangedEvent event = received.get(0);
            assertEquals(Collections.singleton("timeout"), event.getKeys());
            assertEquals("3", event.getChange("timeout").getOldValue());
            assertEquals("8", event.getChange("timeout").getNewValue());
            assertNull(event.getChange("temporary"));
        }
    }
}
