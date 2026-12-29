package com.example.customsurvival;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

/**
 * 드래곤 알이 사라지지 않게 지킨다.
 * - 아이템 상태의 알은 5분이 지나도 사라지지 않고, 불/폭발에도 망가지지 않는다.
 * - 허공(월드 아래)으로 떨어지는 알은 월드 스폰 근처로 되돌린다.
 * 월드 전체 엔티티를 훑지 않고, 알 엔티티가 생길 때만 목록에 넣어 그 목록만 확인한다. (랙 방지)
 */
public final class EggGuard implements Listener, Runnable {
    private final Set<Entity> tracked = new HashSet<>();

    private static void protect(Item item) {
        item.setUnlimitedLifetime(true);
        item.setInvulnerable(true);
    }

    @EventHandler
    public void onItemSpawn(ItemSpawnEvent e) {
        Item item = e.getEntity();
        if (item.getItemStack().getType() == Material.DRAGON_EGG) {
            protect(item);
            tracked.add(item);
        }
    }

    @EventHandler
    public void onSpawn(EntitySpawnEvent e) {
        if (e.getEntity() instanceof FallingBlock falling
                && falling.getBlockData().getMaterial() == Material.DRAGON_EGG) {
            tracked.add(falling);
        }
    }

    /** 청크가 로드될 때 이미 있던 알 엔티티도 보호하고 목록에 넣는다. */
    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent e) {
        for (Entity entity : e.getEntities()) {
            if (entity instanceof Item item && item.getItemStack().getType() == Material.DRAGON_EGG) {
                protect(item);
                tracked.add(item);
            } else if (entity instanceof FallingBlock falling
                    && falling.getBlockData().getMaterial() == Material.DRAGON_EGG) {
                tracked.add(falling);
            }
        }
    }

    /** 5틱마다 호출: 목록에 있는 알 엔티티만 확인한다. */
    @Override
    public void run() {
        if (tracked.isEmpty()) return;
        Iterator<Entity> it = tracked.iterator();
        while (it.hasNext()) {
            Entity entity = it.next();
            if (!entity.isValid()) {
                it.remove();
                continue;
            }
            World world = entity.getWorld();
            if (entity.getLocation().getY() < world.getMinHeight() - 8) {
                it.remove();
                rescue(world, entity);
            }
        }
    }

    private void rescue(World world, Entity entity) {
        entity.remove();
        Location spawn = world.getSpawnLocation();
        spawn.setY(world.getHighestBlockYAt(spawn) + 1);
        Block block = spawn.getBlock();
        if (block.getType().isAir() || block.isPassable()) {
            block.setType(Material.DRAGON_EGG);
        } else {
            world.dropItem(spawn, new ItemStack(Material.DRAGON_EGG));
        }
        Bukkit.broadcast(Component.text("[드래곤 알] 허공으로 떨어진 알을 " + EggTracker.dimension(world)
                + " 스폰 근처(" + spawn.getBlockX() + ", " + spawn.getBlockY() + ", " + spawn.getBlockZ()
                + ")로 되돌렸습니다.", NamedTextColor.LIGHT_PURPLE));
    }
}
