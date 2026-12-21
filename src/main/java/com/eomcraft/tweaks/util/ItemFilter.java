package com.eomcraft.tweaks.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * 설정의 아이템 목록: "modid:item", "modid:*", "#modid:tag".
 * 목록은 한 번만 해석해서({@link Compiled}) 아이디·네임스페이스는 해시 조회, 태그는 태그 확인만 한다.
 */
public final class ItemFilter {
    /** 설정 목록 객체 → 해석 결과. 설정을 다시 불러오면 새 객체가 오므로 그때 다시 해석된다. */
    private static final Map<List<?>, Compiled> COMPILED = Collections.synchronizedMap(new IdentityHashMap<>());

    public record Compiled(Set<ResourceLocation> ids, Set<String> namespaces, List<TagKey<Item>> tags) {
        public boolean matches(Item item) {
            if (!this.tags.isEmpty()) {
                for (TagKey<Item> tag : this.tags) {
                    if (item.builtInRegistryHolder().is(tag)) {
                        return true;
                    }
                }
            }
            if (this.ids.isEmpty() && this.namespaces.isEmpty()) {
                return false;
            }
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            return id != null && (this.ids.contains(id) || this.namespaces.contains(id.getNamespace()));
        }
    }

    public static Compiled compile(List<? extends String> entries) {
        Set<ResourceLocation> ids = new HashSet<>();
        Set<String> namespaces = new HashSet<>();
        List<TagKey<Item>> tags = new ArrayList<>();
        for (String raw : entries) {
            String entry = raw.trim();
            if (entry.startsWith("#")) {
                ResourceLocation tag = ResourceLocation.tryParse(entry.substring(1));
                if (tag != null) {
                    tags.add(TagKey.create(Registries.ITEM, tag));
                }
            } else if (entry.endsWith(":*")) {
                namespaces.add(entry.substring(0, entry.length() - 2));
            } else {
                ResourceLocation id = ResourceLocation.tryParse(entry);
                if (id != null) {
                    ids.add(id);
                }
            }
        }
        return new Compiled(Set.copyOf(ids), Set.copyOf(namespaces), List.copyOf(tags));
    }

    public static boolean matches(String entry, Item item) {
        return compile(List.of(entry)).matches(item);
    }

    public static boolean matchesAny(List<? extends String> entries, Item item) {
        Compiled compiled = COMPILED.get(entries);
        if (compiled == null) {
            synchronized (COMPILED) {
                // 설정을 여러 번 다시 불러와도 오래된 목록이 쌓이지 않게 한다.
                if (COMPILED.size() > 32) {
                    COMPILED.clear();
                }
            }
            compiled = compile(entries);
            COMPILED.put(entries, compiled);
        }
        return compiled.matches(item);
    }

    private ItemFilter() {
    }
}
