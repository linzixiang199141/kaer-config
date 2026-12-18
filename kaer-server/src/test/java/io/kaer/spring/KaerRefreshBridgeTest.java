package io.kaer.spring;

import io.kaer.core.listener.KaerConfigChangedEvent;
import io.kaer.spring.binding.KaerBindingConfiguration;
import java.util.*;
import org.junit.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import static org.junit.Assert.*;

public class KaerRefreshBridgeTest {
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
