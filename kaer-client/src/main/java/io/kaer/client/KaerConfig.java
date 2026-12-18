package io.kaer.client;

import io.kaer.core.listener.ConfigChangeListener;
import java.util.Map;
import java.util.Objects;

/** 单个已订阅配置集的实时读取入口，可由多个业务线程共享。 */
public final class KaerConfig {
    private final KaerClient client;
    private final String dataSetId;

    private final boolean optional;

    KaerConfig(KaerClient client, String dataSetId, boolean optional) {
        this.client = client;
        this.optional = optional;
        this.dataSetId = dataSetId;
    }

    /** 从当前生效快照取值。仅当键不存在时使用默认值，空字符串原样返回。 */
    public String getString(String key, String defaultValue) {
        Objects.requireNonNull(key, "key");
        return snapshot().getOrDefault(key, defaultValue);
    }

    /** 严格读取已装入的数据集。空结果仅表示已装入的快照中没有此键。 */
    public java.util.Optional<String> find(String key) {
        Objects.requireNonNull(key, "key");
        Map<String,String> current = client.current(dataSetId);
        if (current == null) throw new IllegalStateException("Configuration has not loaded: " + dataSetId);
        return java.util.Optional.ofNullable(current.get(key));
    }

    public String getRequired(String key) {
        return find(key).orElseThrow(() -> new java.util.NoSuchElementException(dataSetId + "/" + key));
    }

    public String getOrDefault(String key, String fallback) {
        return getString(key, fallback);
    }

    public ConfigHealth health() { return client.health(dataSetId); }

    /** 在本集通知队列末尾重试失败的接收者。 */
    public void retryNotifications() { client.retryNotifications(dataSetId); }

    /** 异步交付注册时已有的键值（previous 为 null），随后按序交付该键的净变化。 */
    public void onChange(String key, KeyChangeListener listener) {
        client.listen(dataSetId, key, listener);
    }

    /** 异步交付当前或首次装入的非空基线（isInitial），随后按序交付净变化。 */
    public void onChange(ConfigChangeListener listener) {
        client.listen(dataSetId, listener);
    }

    /** 获取本次读取的一致视图；保留该 Map 可在同一版本中读取多个相关键。 */
    public Map<String, String> snapshot() {
        Map<String, String> current = client.current(dataSetId);
        if (current == null) {
            if (optional) return java.util.Collections.emptyMap();
            throw new IllegalStateException("Configuration has not loaded: " + dataSetId);
        }
        return current;
    }
}
