package kr.smp;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.minecart.ExplosiveMinecart;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.TNTPrimeEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

final class BanListener implements Listener {
    private final SmpPlugin plugin;

    BanListener(SmpPlugin plugin) {
        this.plugin = plugin;
    }

    /** 가지고 있으면 안 되는 아이템: 메이스, 창, 돌풍구, 엔드 크리스탈 */
    private static boolean isBanned(ItemStack item) {
        if (item == null) return false;
        Material m = item.getType();
        return m == Material.MACE || m == Material.WIND_CHARGE || m == Material.END_CRYSTAL
                || m.name().endsWith("_SPEAR");
    }

    private static boolean isExplosive(Material m) {
        return m == Material.TNT || m == Material.TNT_MINECART;
    }

    private static void deny(Player p) {
        p.sendActionBar(net.kyori.adventure.text.Component.text("이 서버에서는 금지된 아이템입니다!", NamedTextColor.RED));
    }

    void tick() {
        if (!plugin.getConfig().getBoolean("ban.remove-items", true)) return;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getGameMode() == GameMode.CREATIVE) continue;
            ItemStack[] items = p.getInventory().getContents();
            for (int i = 0; i < items.length; i++) {
                if (isBanned(items[i])) {
                    p.getInventory().setItem(i, null);
                    deny(p);
                }
            }
        }
    }

    @EventHandler
    public void onCraft(PrepareItemCraftEvent e) {
        if (e.getRecipe() == null) return;
        ItemStack result = e.getRecipe().getResult();
        if (isBanned(result) || isExplosive(result.getType())) e.getInventory().setResult(null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent e) {
        if (e.getEntity() instanceof Player && isBanned(e.getItem().getItemStack())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        ItemStack item = e.getItem();
        if (item != null && (isBanned(item) || isExplosive(item.getType()))) {
            e.setUseItemInHand(Event.Result.DENY);
            if (isExplosive(item.getType())) e.setUseInteractedBlock(Event.Result.DENY);
            deny(p);
        }
        Block block = e.getClickedBlock();
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || block == null) return;
        // 네더/엔드의 침대, 네더 밖의 리스폰 정박기는 폭발함
        World.Environment env = block.getWorld().getEnvironment();
        boolean bed = Tag.BEDS.isTagged(block.getType()) && env != World.Environment.NORMAL;
        boolean anchor = block.getType() == Material.RESPAWN_ANCHOR && env != World.Environment.NETHER;
        if (bed || anchor) {
            e.setCancelled(true);
            deny(p);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        if (isExplosive(e.getBlock().getType())) {
            e.setCancelled(true);
            deny(e.getPlayer());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDispense(BlockDispenseEvent e) {
        if (isBanned(e.getItem()) || isExplosive(e.getItem().getType())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onTntPrime(TNTPrimeEvent e) {
        e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPrime(ExplosionPrimeEvent e) {
        if (e.getEntity() instanceof TNTPrimed || e.getEntity() instanceof ExplosiveMinecart) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent e) {
        if (e.getDamager() instanceof Firework && e.getEntity() instanceof Player) {
            e.setCancelled(true);
        } else if (e.getDamager() instanceof Player p
                && (isBanned(p.getInventory().getItemInMainHand()) || isBanned(p.getActiveItem()))) {
            e.setCancelled(true);
            deny(p);
        }
    }
}
