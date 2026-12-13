package com.example.bossarena;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.*;

public class TesseractManager implements Listener {

    private final JavaPlugin plugin;
    private final CustomItemsManager customItemsManager;
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private static final int COOLDOWN_SECONDS = 15;
    private static final int MAX_DISTANCE = 10;
    private static final int BLOCK_DISTANCE = 8;

    public TesseractManager(JavaPlugin plugin, CustomItemsManager customItemsManager) {
        this.plugin = plugin;
        this.customItemsManager = customItemsManager;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    public boolean isTesseract(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        String id = customItemsManager.getCustomItemId(item);
        return "tesseract".equals(id);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack item = event.getItem();
        if (!isTesseract(item)) return;
        event.setCancelled(true);

        Player player = event.getPlayer();
        UUID id = player.getUniqueId();

        long now = System.currentTimeMillis();
        if (cooldowns.containsKey(id)) {
            long last = cooldowns.get(id);
            long remaining = (last + COOLDOWN_SECONDS * 1000L - now) / 1000;
            if (remaining > 0) {
                player.sendMessage(ChatColor.RED + "❌ Тесеракт перезаряжается! Осталось: " + remaining + " сек.");
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1f, 0.5f);
                return;
            }
        }

        Location eye = player.getEyeLocation();
        Vector direction = eye.getDirection().normalize();

        RayTraceResult result = player.getWorld().rayTraceBlocks(eye, direction, BLOCK_DISTANCE);
        Location target;

        if (result != null && result.getHitBlock() != null) {
            Block hit = result.getHitBlock();
            Location hitLoc = hit.getLocation().add(0.5, 0.5, 0.5);
            Vector toPlayer = eye.toVector().subtract(hitLoc.toVector()).normalize();
            target = hitLoc.clone().add(toPlayer.multiply(1.5));
            target.setY(hit.getY() + 1);
        } else {
            target = eye.clone().add(direction.clone().multiply(MAX_DISTANCE));
        }

        if (target.getBlock().getType().isSolid()) {
            player.sendMessage(ChatColor.RED + "❌ Нельзя телепортироваться в блок!");
            player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_LAND, 0.5f, 0.5f);
            return;
        }

        Location start = player.getLocation().clone().add(0, 1, 0);
        player.getWorld().spawnParticle(Particle.PORTAL, start, 100, 0.5, 0.5, 0.5, 0.5);
        player.getWorld().spawnParticle(Particle.END_ROD, start, 20, 0.3, 0.3, 0.3, 0.05);
        player.getWorld().spawnParticle(Particle.DRAGON_BREATH, start, 10, 0.3, 0.3, 0.3, 0.01);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);

        player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 10, 5, true, false));

        player.teleport(target);

        Location finish = target.clone().add(0, 1, 0);
        player.getWorld().spawnParticle(Particle.PORTAL, finish, 100, 0.5, 0.5, 0.5, 0.5);
        player.getWorld().spawnParticle(Particle.END_ROD, finish, 20, 0.3, 0.3, 0.3, 0.05);
        player.getWorld().spawnParticle(Particle.EXPLOSION_EMITTER, finish, 1, 0, 0, 0, 0);
        player.getWorld().playSound(target, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);
        player.getWorld().playSound(target, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.5f, 1.5f);

        for (Player p : player.getWorld().getNearbyPlayers(target, 10)) {
            if (p.equals(player)) continue;
            p.spawnParticle(Particle.FLASH, p.getLocation().add(0, 1, 0), 1, 0, 0, 0, 0);
            p.playSound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.5f, 1.5f);
        }

        cooldowns.put(id, now);
        player.sendMessage(ChatColor.AQUA + "🌀 Тесеракт: телепортация!");
    }
}