package kr.smp;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.persistence.PersistentDataType;

import java.time.Duration;

final class TotemManager implements Listener, CommandExecutor {
    private final SmpPlugin plugin;
    private final NamespacedKey key;

    TotemManager(SmpPlugin plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "totems_used");
    }

    private int used(Player p) {
        return p.getPersistentDataContainer().getOrDefault(key, PersistentDataType.INTEGER, 0);
    }

    private int max() {
        return plugin.getConfig().getInt("totem.max", 2);
    }

    // 토템이 없으면 이벤트가 이미 취소 상태라 여기로 오지 않음
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCheck(EntityResurrectEvent e) {
        if (e.getEntity() instanceof Player p && used(p) >= max()) {
            e.setCancelled(true);
            SmpPlugin.msg(p, "불사의 토템을 모두 사용해서 발동하지 않았습니다.", NamedTextColor.RED);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onUse(EntityResurrectEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        int now = used(p) + 1;
        p.getPersistentDataContainer().set(key, PersistentDataType.INTEGER, now);
        int left = Math.max(0, max() - now);
        p.showTitle(Title.title(
                Component.text(max() + "/" + left + "!", NamedTextColor.GOLD),
                Component.text("불사의 토템이 사용되었습니다! 앞으로 " + left + "개 남았습니다!", NamedTextColor.YELLOW),
                Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(3), Duration.ofMillis(500))));
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        if (plugin.getConfig().getBoolean("totem.reset-on-death", true)) {
            e.getEntity().getPersistentDataContainer().remove(key);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 1) return false;
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            SmpPlugin.msg(sender, "접속 중인 플레이어가 아닙니다.", NamedTextColor.RED);
            return true;
        }
        target.getPersistentDataContainer().remove(key);
        SmpPlugin.msg(sender, target.getName() + "님의 토템 횟수를 초기화했습니다.", NamedTextColor.GREEN);
        return true;
    }
}
