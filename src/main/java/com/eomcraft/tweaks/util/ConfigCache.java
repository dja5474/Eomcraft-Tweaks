package com.eomcraft.tweaks.util;

import java.util.function.Function;
import java.util.function.Supplier;

/**
 * 설정 목록을 매번 문자열로 파싱하지 않도록, 파싱 결과를 원본 객체 기준으로 보관한다.
 * Forge 설정 값은 다시 불러오기 전까지 같은 객체를 돌려주므로, 객체가 바뀔 때만 다시 파싱한다.
 */
public final class ConfigCache<S, T> {
    private final Supplier<S> source;
    private final Function<S, T> parser;
    private volatile Snapshot<S, T> snapshot;

    private record Snapshot<S, T>(S source, T value) {
    }

    public ConfigCache(Supplier<S> source, Function<S, T> parser) {
        this.source = source;
        this.parser = parser;
    }

    public T get() {
        S current = this.source.get();
        Snapshot<S, T> cached = this.snapshot;
        if (cached == null || cached.source != current) {
            cached = new Snapshot<>(current, this.parser.apply(current));
            this.snapshot = cached;
        }
        return cached.value;
    }
}
