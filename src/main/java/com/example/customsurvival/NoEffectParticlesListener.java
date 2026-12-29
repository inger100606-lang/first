package com.example.customsurvival;

import org.bukkit.Bukkit;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * 포션 효과의 몸 주변 파티클을 없앤다. (효과 자체와 상태 아이콘은 그대로)
 * 효과가 정상적으로 걸린 "다음 틱"에 같은 효과를 파티클 없이 갱신한다.
 * (걸리는 효과 자체를 가로채지 않으므로 나약함 같은 효과가 다른 규칙에 영향을 주지 않는다)
 */
public final class NoEffectParticlesListener implements Listener {
    private final JavaPlugin plugin;

    public NoEffectParticlesListener(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEffect(EntityPotionEffectEvent e) {
        PotionEffect effect = e.getNewEffect();
        if (effect == null || !effect.hasParticles()) return;
        if (!(e.getEntity() instanceof LivingEntity)) return;
        LivingEntity living = (LivingEntity) e.getEntity();
        PotionEffectType type = effect.getType();

        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!living.isValid()) return;
            PotionEffect current = living.getPotionEffect(type);
            if (current == null || !current.hasParticles()) return;
            living.addPotionEffect(new PotionEffect(type, current.getDuration(), current.getAmplifier(),
                    current.isAmbient(), false, current.hasIcon()));
        });
    }
}
