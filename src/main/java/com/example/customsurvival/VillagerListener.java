package com.example.customsurvival;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Zombie;
import org.bukkit.entity.ZombieVillager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffectType;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * - 주민이 좀비에게 죽으면 난이도와 상관없이 항상 좀비 주민이 된다.
 * - 좀비 주민 치료(나약함 효과 + 황금 사과)를 직접 처리하고, 치료 시간을 CURE_TICKS 로 줄인다. (바닐라 3~5분)
 */
public final class VillagerListener implements Listener {
    /** 치료 시간 (틱). 1200틱 = 1분 */
    private static final int CURE_TICKS = 1200;

    private final JavaPlugin plugin;
    private final Set<UUID> alreadyInfected = new HashSet<>();

    public VillagerListener(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /** 바닐라가 이미 감염시킨 주민은 건너뛰기 위해 기록한다. */
    @EventHandler
    public void onTransform(EntityTransformEvent e) {
        if (e.getTransformReason() == EntityTransformEvent.TransformReason.INFECTION
                && e.getEntity() instanceof Villager) {
            UUID id = e.getEntity().getUniqueId();
            alreadyInfected.add(id);
            Bukkit.getScheduler().runTaskLater(plugin, () -> alreadyInfected.remove(id), 5L);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent e) {
        if (!(e.getEntity() instanceof Villager villager)) return;
        if (alreadyInfected.remove(villager.getUniqueId())) return;

        EntityDamageEvent last = villager.getLastDamageCause();
        if (!(last instanceof EntityDamageByEntityEvent byEntity) || !(byEntity.getDamager() instanceof Zombie)) return;

        Location loc = villager.getLocation();
        loc.getWorld().spawn(loc, ZombieVillager.class, zombie -> {
            zombie.setVillagerProfession(villager.getProfession());
            zombie.setVillagerType(villager.getVillagerType());
            zombie.setBaby(!villager.isAdult());
            if (villager.customName() != null) {
                zombie.customName(villager.customName());
            }
            zombie.setRemoveWhenFarAway(false);
        });
    }

    /** 나약함이 걸린 좀비 주민에게 황금 사과를 먹이면 치료가 시작된다. (직접 처리해서 확실하게 동작하게 한다) */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCure(PlayerInteractEntityEvent e) {
        if (!(e.getRightClicked() instanceof ZombieVillager)) return;
        ZombieVillager zombie = (ZombieVillager) e.getRightClicked();
        Player player = e.getPlayer();

        ItemStack inHand = player.getInventory().getItem(e.getHand());
        if (inHand == null || inHand.getType() != Material.GOLDEN_APPLE) return;
        if (zombie.isConverting()) return;

        if (!zombie.hasPotionEffect(PotionEffectType.WEAKNESS)) {
            player.sendActionBar(Component.text("나약함 효과가 걸려 있어야 치료할 수 있어요. (투척용 나약함 물약을 먼저 맞히세요)",
                    NamedTextColor.YELLOW));
            return;
        }

        e.setCancelled(true); // 바닐라가 한 번 더 처리하지 않도록 이쪽에서 전부 처리한다
        if (player.getGameMode() != GameMode.CREATIVE) {
            inHand.setAmount(inHand.getAmount() - 1);
            player.getInventory().setItem(e.getHand(), inHand.getAmount() <= 0 ? null : inHand);
        }
        zombie.setConversionTime(CURE_TICKS);
        zombie.setConversionPlayer(player);
        player.sendActionBar(Component.text("치료를 시작했습니다. (약 1분)", NamedTextColor.GREEN));
    }
}
