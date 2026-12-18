package io.kaer.spring;

import io.kaer.core.listener.ConfigChange;
import io.kaer.core.listener.KaerConfigChangedEvent;
import io.kaer.spring.binding.BindingRegistry;
import io.kaer.spring.binding.SpringKaerListeners;
import java.util.*;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.event.ContextRefreshedEvent;

/** 在 Spring 单例准备好之前按集暂存净变化，完成绑定后再通知业务方法。 */
final class KaerRefreshBridge {
    private final Map<String, PendingChanges> pending = new LinkedHashMap<>();
    private ConfigurableApplicationContext ready;
    private volatile boolean closed;
    private final java.util.concurrent.CountDownLatch beansReady = new java.util.concurrent.CountDownLatch(1);

    /** SDK 通知线程等待初始化完成，使通知版本覆盖同步 Spring 刷新。 */
    void deliver(KaerConfigChangedEvent event) {
        try {
            beansReady.await();
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Spring refresh interrupted", failure);
        }
        changed(event);
    }

    synchronized void close() {
        closed = true;
        pending.clear();
        ready = null;
        beansReady.countDown();
    }

    /** 积压事件在锁外投递。排空期间到达的事件进入下一批，避免新通知越过积压通知。 */
    void attach(ConfigurableApplicationContext context) {
        context.addApplicationListener((ContextRefreshedEvent event) -> {
            if (event.getApplicationContext() != context) return;
            while (true) {
                Map<String, PendingChanges> backlog;
                synchronized (this) {
                    if (closed) return;
                    if (pending.isEmpty()) {
                        ready = context;
                        beansReady.countDown();
                        return;
                    }
                    backlog = new LinkedHashMap<>(pending);
                    pending.clear();
                }
                backlog.forEach((dataSetId, batch) -> publish(context,
                        KaerConfigChangedEvent.fromChanges(dataSetId, batch.changes), batch.touched));
            }
        });
    }

    void changed(KaerConfigChangedEvent event) {
        ConfigurableApplicationContext context;
        synchronized (this) {
            if (closed) return;
            context = ready;
            if (context == null) {
                pending.computeIfAbsent(event.getDataSetId(), ignored -> new PendingChanges()).add(event);
                return;
            }
        }
        if (context.isActive()) publish(context, event, event.getKeys());
    }

    private void publish(ConfigurableApplicationContext context, KaerConfigChangedEvent event, Set<String> touched) {
        if (closed) return;
        RuntimeException failure = null;
        try { context.getBean(BindingRegistry.class).refresh(event.getDataSetId(), touched); }
        catch (RuntimeException e) { failure = e; }
        if (!closed && !event.getKeys().isEmpty()) {
            try { context.getBean(SpringKaerListeners.class).publish(event); }
            catch (RuntimeException e) { failure = e; }
            if (!closed) context.publishEvent(new io.kaer.spring.KaerConfigChangedEvent(context, event));
        }
        if (failure != null) throw failure;
    }

    private static final class PendingChanges {
        // 初始化中的 Bean 可能读过中间值，所以即使某个键最后改回原值，也要重新检查其字段绑定。
        final Set<String> touched = new TreeSet<>();
        final Map<String, ConfigChange> changes = new TreeMap<>();

        void add(KaerConfigChangedEvent event) {
            touched.addAll(event.getKeys());
            event.getChanges().forEach((key, latest) -> {
                ConfigChange first = changes.get(key);
                String oldValue = first == null ? latest.getOldValue() : first.getOldValue();
                String newValue = latest.getNewValue();
                if (Objects.equals(oldValue, newValue)) changes.remove(key);
                else changes.put(key, new ConfigChange(oldValue, newValue));
            });
        }
    }
}
