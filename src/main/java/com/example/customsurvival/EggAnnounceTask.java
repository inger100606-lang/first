package com.example.customsurvival;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 5분마다 드래곤 알의 위치를 (어디에 있든) 전체 채팅으로 알립니다.
 * 로드된 청크를 한 번에 훑으면 순간적으로 랙이 걸리므로, 한 틱에 몇 개씩 나눠서 훑은 뒤 결과를 공지합니다.
 */
public final class EggAnnounceTask implements Runnable {
    private static final int CHUNKS_PER_TICK = 4;

    private final JavaPlugin plugin;
    private final EggTracker tracker;
    private boolean running;

    public EggAnnounceTask(JavaPlugin plugin, EggTracker tracker) {
        this.plugin = plugin;
        this.tracker = tracker;
    }

    @Override
    public void run() {
        if (running) return;
        running = true;

        List<Chunk> chunks = new ArrayList<>();
        for (World world : Bukkit.getWorlds()) {
            chunks.addAll(Arrays.asList(world.getLoadedChunks()));
        }
        List<EggTracker.Found> found = new ArrayList<>();

        new BukkitRunnable() {
            private int index = 0;

            @Override
            public void run() {
                int end = Math.min(chunks.size(), index + CHUNKS_PER_TICK);
                for (; index < end; index++) {
                    Chunk chunk = chunks.get(index);
                    if (chunk.isLoaded()) {
                        found.addAll(tracker.scanChunk(chunk));
                    }
                }
                if (index < chunks.size()) return;

                cancel();
                found.addAll(tracker.scanPlayers());
                found.addAll(tracker.remembered());
                for (EggTracker.Found f : found) {
                    Bukkit.broadcast(Component.text(EggTracker.format(f), NamedTextColor.LIGHT_PURPLE));
                }
                tracker.save();
                EggAnnounceTask.this.running = false;
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }
}
