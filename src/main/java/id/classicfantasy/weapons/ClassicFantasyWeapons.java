
package id.classicfantasy.weapons;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ClassicFantasyWeapons extends JavaPlugin implements Listener {

    private NamespacedKey weaponKey;
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    @Override
    public void onEnable() {
        weaponKey = new NamespacedKey(this, "classic_fantasy_item");
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("Classic Fantasy Weapons aktif.");
    }

    private ItemStack createCosmeticWeapon() {
        ItemStack item = new ItemStack(Material.DIAMOND_SWORD);
        ItemMeta meta = item.getItemMeta();

        meta.setDisplayName(ChatColor.WHITE + "" + ChatColor.BOLD + "Pedang Cahaya");
        meta.setLore(List.of(
                ChatColor.GRAY + "Senjata fantasi klasik",
                ChatColor.WHITE + "Kilau putih saat mengenai target",
                ChatColor.AQUA + "Skill: Ledakan Sihir",
                ChatColor.YELLOW + "Klik kanan untuk menggunakan skill"
        ));

        meta.getPersistentDataContainer().set(
                weaponKey, PersistentDataType.BYTE, (byte) 1
        );

        item.setItemMeta(meta);
        return item;
    }

    private boolean isOurItem(ItemStack item) {
        if (item == null || item.getType() == Material.AIR || !item.hasItemMeta()) {
            return false;
        }

        Byte marker = item.getItemMeta().getPersistentDataContainer()
                .get(weaponKey, PersistentDataType.BYTE);

        return marker != null && marker == (byte) 1;
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        if (!command.getName().equalsIgnoreCase("cfw")) return false;

        if (!sender.hasPermission("cfw.admin")) {
            sender.sendMessage(ChatColor.RED + "Kamu tidak punya izin.");
            return true;
        }

        if (args.length != 2 || !args[0].equalsIgnoreCase("give")) {
            sender.sendMessage(ChatColor.YELLOW + "Gunakan: /cfw give <nama-pemain>");
            return true;
        }

        Player target = getServer().getPlayerExact(args[1]);

        if (target == null) {
            sender.sendMessage(ChatColor.RED + "Pemain tidak ditemukan atau sedang offline.");
            return true;
        }

        target.getInventory().addItem(createCosmeticWeapon());
        target.sendMessage(ChatColor.WHITE + "Kamu menerima Pedang Cahaya!");
        sender.sendMessage(ChatColor.GREEN + "Pedang Cahaya diberikan kepada " + target.getName() + ".");

        return true;
    }

    @EventHandler
    public void onRightClick(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;

        if (event.getAction() != Action.RIGHT_CLICK_AIR
                && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Player player = event.getPlayer();

        if (!isOurItem(player.getInventory().getItemInMainHand())) return;

        event.setCancelled(true);
        useMagicExplosion(player);
    }

    private void useMagicExplosion(Player player) {
        long now = System.currentTimeMillis();
        long last = cooldowns.getOrDefault(player.getUniqueId(), 0L);

        if (now - last < 5000) {
            player.sendMessage(ChatColor.RED + "Skill masih cooldown!");
            return;
        }

        cooldowns.put(player.getUniqueId(), now);

        var location = player.getLocation();

        player.getWorld().spawnParticle(
                Particle.EXPLOSION,
                location,
                1
        );

        player.getWorld().spawnParticle(
                Particle.END_ROD,
                location,
                45, 1.5, 1.0, 1.5, 0.08
        );

        player.getWorld().playSound(
                location,
                Sound.ENTITY_GENERIC_EXPLODE,
                1.0f, 1.2f
        );

        for (Entity entity : player.getNearbyEntities(4, 4, 4)) {
            if (entity instanceof LivingEntity target
                    && target != player) {
                target.damage(7.0, player);
            }
        }

        player.sendMessage(ChatColor.AQUA + "Ledakan Sihir!");
    }

    @EventHandler
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;

        if (!isOurItem(player.getInventory().getItemInMainHand())) return;

        var target = event.getEntity();
        target.getWorld().spawnParticle(
                Particle.END_ROD,
                target.getLocation().add(0, 1.0, 0),
                18, 0.35, 0.45, 0.35, 0.02
        );

        target.getWorld().spawnParticle(
                Particle.FIREWORK,
                target.getLocation().add(0, 1.0, 0),
                8, 0.25, 0.3, 0.25, 0.01
        );
    }
}
