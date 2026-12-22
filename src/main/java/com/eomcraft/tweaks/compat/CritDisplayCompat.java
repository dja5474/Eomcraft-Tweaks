package com.eomcraft.tweaks.compat;

import com.mojang.logging.LogUtils;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;

/**
 * 피해 숫자 모드의 치명타 표시를 Apothic 치명타에 맞춘다 (server.ApothicCrits에서 부름).
 * <ul>
 *   <li>Shatterpoint: CriticalHitEvent에서 isVanillaCritical()이면 대상을 SPCommonEvents.PENDING_CRIT_TARGETS에 넣고,
 *       actuallyHurt에서 그 대상을 꺼내 노란 치명타 숫자로 띄운다. 점프 치명타를 꺼도 isVanillaCritical()은 그대로라서
 *       점프 공격이 치명타로 표시된다 → 꺼진 점프 치명타는 목록에서 빼고, Apothic 치명타는 목록에 넣는다.</li>
 *   <li>Target Dummy (dummmmmmy): CriticalHitEvent에서 isCriticalHit()이면 ModEvents.onEntityCriticalHit(player, target, 배율)로
 *       "피해 (배율x)" 치명타 숫자를 기록한다 → Apothic 치명타일 때 같은 메서드를 부른다.</li>
 * </ul>
 * 두 모드 모두 API가 없어서 공개 static 멤버를 리플렉션으로 쓴다. 모드가 없거나 구조가 바뀌면 경고만 남기고 넘어간다.
 */
public final class CritDisplayCompat {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static boolean resolved;
    private static Set<Entity> shatterpointPending;
    private static MethodHandle dummyCrit;
    /** 이번 틱에 Apothic 치명타로 Shatterpoint 목록에 넣은 대상. 피해가 무적 시간 등으로 막혀 남은 것은 틱 끝에 뺀다. */
    private static final List<Entity> ADDED = new ArrayList<>();

    private CritDisplayCompat() {
    }

    @SuppressWarnings("unchecked")
    private static void resolve() {
        if (resolved) {
            return;
        }
        resolved = true;
        ClassLoader loader = CritDisplayCompat.class.getClassLoader();
        if (ModList.get().isLoaded("shatterpoint")) {
            try {
                Class<?> events = Class.forName("org.celestialworkshop.shatterpoint.SPCommonEvents", true, loader);
                shatterpointPending = (Set<Entity>) events.getField("PENDING_CRIT_TARGETS").get(null);
            } catch (ReflectiveOperationException | RuntimeException e) {
                LOGGER.warn("Shatterpoint crit popups: SPCommonEvents.PENDING_CRIT_TARGETS not found, Apothic crits won't show as crits", e);
            }
        }
        if (ModList.get().isLoaded("dummmmmmy")) {
            try {
                Class<?> events = Class.forName("net.mehvahdjukaar.dummmmmmy.common.ModEvents", true, loader);
                dummyCrit = MethodHandles.publicLookup().findStatic(events, "onEntityCriticalHit",
                        MethodType.methodType(void.class, Player.class, Entity.class, float.class));
            } catch (ReflectiveOperationException | RuntimeException e) {
                LOGGER.warn("Target Dummy crit numbers: ModEvents.onEntityCriticalHit not found, Apothic crits won't show as crits", e);
            }
        }
    }

    /** 꺼진 점프 치명타: Shatterpoint가 이 타격을 치명타로 표시하지 않게 한다. */
    public static void forgetJumpCrit(Entity target) {
        resolve();
        if (shatterpointPending != null) {
            shatterpointPending.remove(target);
        }
    }

    /** Apothic 치명타: 두 모드에 치명타로 알린다. 곧 이어지는 같은 공격의 actuallyHurt에서 치명타 숫자로 뜬다. */
    public static void markCrit(Player attacker, Entity target, float multiplier) {
        resolve();
        if (shatterpointPending != null && shatterpointPending.add(target)) {
            ADDED.add(target);
        }
        if (dummyCrit != null) {
            try {
                dummyCrit.invokeExact(attacker, target, multiplier);
            } catch (Throwable t) {
                LOGGER.warn("Target Dummy crit numbers: onEntityCriticalHit failed, disabling", t);
                dummyCrit = null;
            }
        }
    }

    /** 서버 틱 끝. */
    public static void endTick() {
        if (ADDED.isEmpty()) {
            return;
        }
        for (Entity target : ADDED) {
            shatterpointPending.remove(target);
        }
        ADDED.clear();
    }
}
