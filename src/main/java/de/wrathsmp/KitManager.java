package de.wrathsmp;

import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.*;
import java.util.*;

public final class KitManager implements Listener, CommandExecutor {
    private final JavaPlugin plugin;
    private final File file;
    private final YamlConfiguration data;
    private final Map<UUID, String> naming = new HashMap<>();

    private String col(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    public KitManager(JavaPlugin p) {
        plugin = p;
        file = new File(p.getDataFolder(), "kits.yml");
        data = YamlConfiguration.loadConfiguration(file);
    }

    private void save() {
        try {
            data.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe(e.getMessage());
        }
    }

    private List<String> names() {
        var sec = data.getConfigurationSection("kits");
        if (sec == null) return new ArrayList<>();
        return new ArrayList<>(sec.getKeys(false));
    }

    private ItemStack item(Material material, String title, String... lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(col(title));
        meta.setLore(Arrays.stream(lore).map(this::col).toList());
        stack.setItemMeta(meta);
        return stack;
    }

    private void open(Player player, int requestedPage) {
        List<String> all = names();
        int pages = Math.max(1, (all.size() + 44) / 45);
        int page = Math.max(0, Math.min(requestedPage, pages - 1));
        Inventory inv = Bukkit.createInventory(null, 54,
                col("&8WrathSMP &7- &eKits &8(" + (page + 1) + ")"));

        // Kit-Icons behalten ihre feste Zuordnung: Index = Seite * 45 + GUI-Slot.
        // Freie Kit-Slots werden absichtlich nicht durch andere Kits aufgefüllt.
        for (int slot = 0; slot < 45; slot++) {
            int index = page * 45 + slot;
            if (index >= all.size()) break;
            inv.setItem(slot, item(Material.CHEST, "&6" + all.get(index),
                    "&7Klicken zum Erhalten"));
        }

        // Die Navigation liegt als zusammenhängende Gruppe mittig in der unteren Reihe.
        inv.setItem(46, item(Material.ARROW, "&eVorherige Seite"));
        inv.setItem(47, item(Material.NETHER_STAR, "&aKit erstellen",
                "&7Admin: aktuelles Inventar speichern"));
        inv.setItem(48, item(Material.ENDER_CHEST, "&eVerwalten"));
        inv.setItem(49, item(Material.PAPER, "&fSeite &e" + (page + 1) + "&7/&e" + pages));
        inv.setItem(50, item(Material.BARRIER, "&cSchließen"));
        inv.setItem(51, item(Material.ARROW, "&eNächste Seite"));
        player.openInventory(inv);
    }

    private void saveKit(Player player, String name) {
        String base = "kits." + name;
        data.set(base + ".items", Arrays.asList(player.getInventory().getStorageContents().clone()));
        data.set(base + ".armor", Arrays.asList(player.getInventory().getArmorContents().clone()));
        data.set(base + ".offhand", player.getInventory().getItemInOffHand());
        save();
    }

    private ItemStack[] readItems(String path, int size) {
        ItemStack[] result = new ItemStack[size];
        List<?> stored = data.getList(path);
        if (stored == null) return result;
        for (int i = 0; i < Math.min(size, stored.size()); i++) {
            Object value = stored.get(i);
            if (value instanceof ItemStack stack) result[i] = stack.clone();
        }
        return result;
    }

    private void give(Player player, String name) {
        String base = "kits." + name;
        List<?> legacyItems = data.getList(base);
        if (!data.isConfigurationSection(base) && legacyItems == null) {
            player.sendMessage(col("&cKit nicht gefunden."));
            return;
        }

        // Inventar-Slots werden 1:1 wiederhergestellt, statt Items zusammenzuschieben.
        if (legacyItems != null) {
            ItemStack[] storage = new ItemStack[player.getInventory().getStorageContents().length];
            for (int i = 0; i < Math.min(storage.length, legacyItems.size()); i++) {
                Object value = legacyItems.get(i);
                if (value instanceof ItemStack stack) storage[i] = stack.clone();
            }
            player.getInventory().setStorageContents(storage);
            player.getInventory().setArmorContents(new ItemStack[player.getInventory().getArmorContents().length]);
            player.getInventory().setItemInOffHand(null);
        } else {
            player.getInventory().setStorageContents(readItems(base + ".items",
                    player.getInventory().getStorageContents().length));
            player.getInventory().setArmorContents(readItems(base + ".armor",
                    player.getInventory().getArmorContents().length));
            ItemStack offhand = data.getItemStack(base + ".offhand");
            player.getInventory().setItemInOffHand(offhand == null ? null : offhand.clone());
        }
        player.updateInventory();
        player.sendMessage(col("&6WrathSMP &8» &aDu hast das Kit &e" + name + " &aerhalten!"));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("kits")) {
            if (sender instanceof Player player) open(player, 0);
            else sender.sendMessage("Players only.");
            return true;
        }

        // /kit ohne Argumente öffnet dasselbe GUI wie /kits.
        if (args.length == 0) {
            if (sender instanceof Player player) open(player, 0);
            else sender.sendMessage("Players only.");
            return true;
        }

        if (args[0].equalsIgnoreCase("list")) {
            sender.sendMessage("Kits: " + String.join(", ", names()));
            return true;
        }

        if (!sender.hasPermission("wrathsmp.kits.admin")) {
            sender.sendMessage(col("&cKeine Berechtigung."));
            return true;
        }

        if (args[0].equalsIgnoreCase("create") && args.length > 1 && sender instanceof Player player) {
            saveKit(player, args[1]);
            player.sendMessage(col("&aKit erstellt."));
            return true;
        }
        if (args[0].equalsIgnoreCase("delete") && args.length > 1) {
            data.set("kits." + args[1], null);
            save();
            sender.sendMessage(col("&aKit gelöscht."));
            return true;
        }
        if (args[0].equalsIgnoreCase("give") && args.length > 2) {
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target != null) give(target, args[2]);
            else sender.sendMessage(col("&cSpieler nicht online."));
            return true;
        }
        if (args[0].equalsIgnoreCase("giveall") && args.length > 1) {
            String kitName = args[1];
            String base = "kits." + kitName;
            if (!data.isConfigurationSection(base) && data.getList(base) == null) {
                sender.sendMessage(col("&cKit nicht gefunden."));
                return true;
            }
            int count = 0;
            for (Player online : Bukkit.getOnlinePlayers()) {
                give(online, kitName);
                count++;
            }
            sender.sendMessage(col("&aKit &e" + kitName + " &awurde an &e" + count
                    + " &aonline Spieler vergeben."));
            return true;
        }
        sender.sendMessage(col("&cUngültiger Befehl."));
        return true;
    }

    @EventHandler
    public void click(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = event.getView().getTitle();
        if (!title.startsWith(col("&8WrathSMP &7- &eKits"))) return;
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;

        int page = 0;
        try {
            page = Integer.parseInt(title.substring(title.lastIndexOf('(') + 1,
                    title.lastIndexOf(')'))) - 1;
        } catch (Exception ignored) { }

        int slot = event.getRawSlot();
        if (slot >= 0 && slot < 45) {
            List<String> all = names();
            int index = page * 45 + slot;
            if (index < all.size()) give(player, all.get(index));
        } else if (slot == 46) {
            open(player, page - 1);
        } else if (slot == 47) {
            if (!player.hasPermission("wrathsmp.kits.admin")) return;
            naming.put(player.getUniqueId(), "create");
            player.closeInventory();
            player.sendMessage(col("&aKitname in den Chat schreiben (cancel zum Abbrechen)."));
        } else if (slot == 50) {
            player.closeInventory();
        } else if (slot == 51) {
            open(player, page + 1);
        }
    }

    @EventHandler
    public void drag(InventoryDragEvent event) {
        if (event.getView().getTitle().startsWith(col("&8WrathSMP &7- &eKits"))) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void chat(org.bukkit.event.player.AsyncPlayerChatEvent event) {
        if (naming.remove(event.getPlayer().getUniqueId()) == null) return;
        event.setCancelled(true);
        String name = event.getMessage().trim();
        Bukkit.getScheduler().runTask(plugin, () -> {
            Player player = event.getPlayer();
            if (name.equalsIgnoreCase("cancel")) return;
            if (!name.matches("[A-Za-z0-9_-]{1,24}")) {
                player.sendMessage(col("&cUngültiger Kitname."));
                return;
            }
            saveKit(player, name);
            player.sendMessage(col("&aKit " + name + " erstellt."));
        });
    }
}
