package ru.legendary.tnt;

import java.util.List;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.data.Rail;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.minecart.ExplosiveMinecart;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.vehicle.VehicleDestroyEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public class LegendaryTnt extends JavaPlugin implements Listener {

    /** Cooldown in ticks (5 seconds). */
    private static final int COOLDOWN_TICKS = 100;

    private NamespacedKey key;

    @Override
    public void onEnable() {
        this.key = new NamespacedKey(this, "legendary_tnt");
        getServer().getPluginManager().registerEvents(this, this);
    }

    /** Builds the legendary item. */
    private ItemStack createItem() {
        ItemStack item = new ItemStack(Material.TNT_MINECART);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("\u2728 \u041b\u0435\u0433\u0435\u043d\u0434\u0430\u0440\u043d\u0430\u044f \u0412\u0430\u0433\u043e\u043d\u0435\u0442\u043a\u0430 \u0421 \u0422\u043d\u0442 \u2728", NamedTextColor.GOLD)
                .decoration(TextDecoration.BOLD, true)
                .decoration(TextDecoration.ITALIC, false));
        meta.lore(List.of(Component.text("\u0411\u0435\u0441\u043a\u043e\u043d\u0435\u0447\u043d\u043e \u043f\u043e\u043f\u043e\u043b\u043d\u044f\u0435\u0442\u0441\u044f \u0438 \u0438\u043c\u0435\u0435\u0442 \u043a\u0434 5 \u0441\u0435\u043a\u0443\u043d\u0434", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false)));
        meta.setEnchantmentGlintOverride(true);
        meta.setMaxStackSize(1);
        meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    private boolean isLegendaryItem(ItemStack item) {
        if (item == null || item.getType() != Material.TNT_MINECART || !item.hasItemMeta()) {
            return false;
        }
        return item.getItemMeta().getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    private boolean isLegendaryCart(Entity entity) {
        return entity instanceof ExplosiveMinecart
                && entity.getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        ItemStack item = event.getItem();
        if (!isLegendaryItem(item)) {
            return;
        }

        event.setCancelled(true);

        Block block = event.getClickedBlock();
        if (block == null || !Tag.RAILS.isTagged(block.getType())) {
            return;
        }

        Player player = event.getPlayer();
        if (player.hasCooldown(Material.TNT_MINECART)) {
            return;
        }

        double y = block.getY() + 0.0625;
        if (block.getBlockData() instanceof Rail rail && rail.getShape().name().startsWith("ASCENDING")) {
            y += 0.5;
        }
        Location loc = new Location(block.getWorld(), block.getX() + 0.5, y, block.getZ() + 0.5);

        block.getWorld().spawn(loc, ExplosiveMinecart.class, cart ->
                cart.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1));

        player.setCooldown(Material.TNT_MINECART, COOLDOWN_TICKS);
        if (event.getHand() != null) {
            player.swingHand(event.getHand());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDestroy(VehicleDestroyEvent event) {
        if (isLegendaryCart(event.getVehicle())) {
            event.setCancelled(true);
            event.getVehicle().remove();
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        Player target;
        if (args.length > 0) {
            target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                sender.sendMessage(Component.text("\u0418\u0433\u0440\u043e\u043a \u043d\u0435 \u043d\u0430\u0439\u0434\u0435\u043d.", NamedTextColor.RED));
                return true;
            }
        } else if (sender instanceof Player self) {
            target = self;
        } else {
            sender.sendMessage(Component.text("\u0423\u043a\u0430\u0436\u0438\u0442\u0435 \u043d\u0438\u043a \u0438\u0433\u0440\u043e\u043a\u0430.", NamedTextColor.RED));
            return true;
        }

        target.getInventory().addItem(createItem()).values()
                .forEach(left -> target.getWorld().dropItemNaturally(target.getLocation(), left));
        sender.sendMessage(Component.text("\u0412\u044b\u0434\u0430\u043d\u0430 \u041b\u0435\u0433\u0435\u043d\u0434\u0430\u0440\u043d\u0430\u044f \u0412\u0430\u0433\u043e\u043d\u0435\u0442\u043a\u0430 \u0421 \u0422\u043d\u0442: " + target.getName(),
                NamedTextColor.GREEN));
        return true;
    }
}
