package kr.smp;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

final class CombatManager implements Listener {
    private final SmpPlugin plugin;
    private final Map<UUID, Long> until = new HashMap<>();

    CombatManager(SmpPlugin plugin) {
        this.plugin = plugin;
    }

    boolean inCombat(Player p) {
        Long end = until.get(p.getUniqueId());
        return end != null && end > System.currentTimeMillis();
    }

    private void tag(Player p) {
        if (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR) return;
        if (!inCombat(p)) {
            SmpPlugin.msg(p, "컴뱃에 걸렸습니다! 겉날개, 엔더상자, 셜커상자를 쓸 수 없습니다.", NamedTextColor.RED);
        }
        until.put(p.getUniqueId(), System.currentTimeMillis()
                + plugin.getConfig().getInt("combat.seconds", 30) * 1000L);
        if (p.isGliding()) p.setGliding(false);
        if (isLocked(p.getOpenInventory().getTopInventory().getType())) p.closeInventory();
    }

    private static boolean isLocked(InventoryType type) {
        return type == InventoryType.ENDER_CHEST || type == InventoryType.SHULKER_BOX;
    }

    void tick() {
        long now = System.currentTimeMillis();
        until.entrySet().removeIf(entry -> {
            Player p = Bukkit.getPlayer(entry.getKey());
            long left = entry.getValue() - now;
            if (left <= 0) {
                if (p != null) p.sendActionBar(Component.text("컴뱃이 해제되었습니다.", NamedTextColor.GREEN));
                return true;
            }
            if (p != null) {
                p.sendActionBar(Component.text("⚔ 컴뱃 " + ((left + 999) / 1000) + "초", NamedTextColor.RED));
            }
            return false;
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player victim) || e.getDamage() <= 0) return;
        Player attacker = null;
        if (e.getDamager() instanceof Player p) attacker = p;
        else if (e.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Player p) attacker = p;
        if (attacker == null || attacker.equals(victim)) return;
        tag(attacker);
        tag(victim);
    }

    @EventHandler(ignoreCancelled = true)
    public void onGlide(EntityToggleGlideEvent e) {
        if (e.isGliding() && e.getEntity() instanceof Player p && inCombat(p)) {
            e.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPearl(PlayerTeleportEvent e) {
        if (e.getCause() != PlayerTeleportEvent.TeleportCause.ENDER_PEARL || !inCombat(e.getPlayer())) return;
        double max = plugin.getConfig().getDouble("combat.pearl-max-distance", 30);
        boolean otherWorld = !e.getFrom().getWorld().equals(e.getTo().getWorld());
        if (otherWorld || e.getFrom().distance(e.getTo()) > max) {
            e.setCancelled(true);
            SmpPlugin.msg(e.getPlayer(), "컴뱃 중에는 " + (int) max + "블록 넘게 진주를 탈 수 없습니다!", NamedTextColor.RED);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent e) {
        if (e.getPlayer() instanceof Player p && inCombat(p) && isLocked(e.getInventory().getType())) {
            e.setCancelled(true);
            SmpPlugin.msg(p, "컴뱃 중에는 엔더상자와 셜커상자를 쓸 수 없습니다!", NamedTextColor.RED);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        until.remove(e.getEntity().getUniqueId());
        var at = e.getEntity().getLocation();
        SmpPlugin.msg(e.getEntity(), "사망 위치: " + at.getWorld().getName() + " "
                + at.getBlockX() + ", " + at.getBlockY() + ", " + at.getBlockZ(), NamedTextColor.GRAY);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        // 서버 종료 때는 처벌하지 않음
        if (inCombat(p) && !Bukkit.isStopping() && plugin.getConfig().getBoolean("combat.kill-on-quit")) {
            p.setHealth(0);
            Bukkit.broadcast(Component.text(p.getName() + "님이 컴뱃 중에 나가 사망했습니다.", NamedTextColor.RED));
        }
    }
}
