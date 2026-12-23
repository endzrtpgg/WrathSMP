package de.wrathsmp;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public final class BedrockKastenManager implements CommandExecutor, TabCompleter {
    private static final String CONFIG_PATH = "bedrockKasten.blocks";
    private static final String ACTIVE_PATH = "bedrockKasten.active";
    private static final int[] SIZES = {10, 20, 30, 40, 50};
    private final WrathSMP plugin;

    public BedrockKastenManager(WrathSMP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("wrathsmp.bedrockkasten.admin")) {
            sender.sendMessage(ChatColor.RED + "Dafür hast du keine Berechtigung.");
            return true;
        }

        if (command.getName().equalsIgnoreCase("BedrockKasten")) {
            if (!(sender instanceof Player creator)) {
                sender.sendMessage(ChatColor.RED + "Diesen Befehl kann nur ein Spieler ausführen.");
                return true;
            }
            if (args.length != 2 || !args[0].equalsIgnoreCase("create")) {
                sender.sendMessage(ChatColor.YELLOW + "Benutzung: /BedrockKasten Create <10|20|30|40|50>");
                return true;
            }

            int size;
            try {
                size = Integer.parseInt(args[1]);
            } catch (NumberFormatException exception) {
                sender.sendMessage(ChatColor.RED + "Erlaubte Größen: 10, 20, 30, 40 oder 50.");
                return true;
            }
            boolean allowed = false;
            for (int option : SIZES) if (option == size) allowed = true;
            if (!allowed) {
                sender.sendMessage(ChatColor.RED + "Erlaubte Größen: 10, 20, 30, 40 oder 50.");
                return true;
            }
            create(creator, size);
            return true;
        }

        if (command.getName().equalsIgnoreCase("RemoveBedrockKasten")) {
            if (!(sender instanceof Player remover)) {
                sender.sendMessage(ChatColor.RED + "Diesen Befehl kann nur ein Spieler ausführen.");
                return true;
            }
            remove(remover);
            return true;
        }
        return false;
    }

    private void create(Player creator, int size) {
        if (plugin.getConfig().getBoolean(ACTIVE_PATH, false)
                || !plugin.getConfig().getStringList(CONFIG_PATH).isEmpty()) {
            creator.sendMessage(ChatColor.RED + "Es existiert bereits ein Bedrock-Kasten. Entferne ihn zuerst.");
            return;
        }

        World world = creator.getWorld();
        int centerX = creator.getLocation().getBlockX();
        int centerZ = creator.getLocation().getBlockZ();
        int floorY = creator.getLocation().getBlockY() - 1;
        int minX = centerX - (size - 1) / 2;
        int minZ = centerZ - (size - 1) / 2;
        int maxX = minX + size - 1;
        int maxZ = minZ + size - 1;

        Map<Block, BlockData> originals = new LinkedHashMap<>();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                remember(world.getBlockAt(x, floorY, z), originals);
                for (int y = floorY + 1; y < floorY + size; y++) {
                    if (x == minX || x == maxX || z == minZ || z == maxZ) {
                        remember(world.getBlockAt(x, y, z), originals);
                    }
                }
                remember(world.getBlockAt(x, floorY + size, z), originals);
            }
        }

        for (Map.Entry<Block, BlockData> entry : originals.entrySet()) {
            Block block = entry.getKey();
            int y = block.getY();
            boolean roof = y == floorY + size;
            boolean floor = y == floorY;
            block.setType(roof ? Material.BARRIER : Material.BEDROCK, false);
        }

        List<String> saved = new ArrayList<>();
        for (Map.Entry<Block, BlockData> entry : originals.entrySet()) {
            Block block = entry.getKey();
            saved.add(world.getUID() + "|" + block.getX() + "|" + block.getY() + "|" + block.getZ()
                    + "|" + entry.getValue().getAsString());
        }
        plugin.getConfig().set(CONFIG_PATH, saved);
        plugin.getConfig().set(ACTIVE_PATH, true);
        plugin.saveConfig();

        Location middleOfFloor = new Location(world, centerX + 0.5, floorY + 1.0, centerZ + 0.5);
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.teleport(middleOfFloor);
            player.sendTitle(ChatColor.AQUA + "Bedrock Kasten",
                    ChatColor.GRAY + "Wurde erstellt – alle wurden teleportiert!", 10, 70, 20);
        }
        creator.sendMessage(ChatColor.GREEN + "Bedrock-Kasten (" + size + "x" + size + ") wurde erstellt.");
    }

    private void remember(Block block, Map<Block, BlockData> originals) {
        originals.putIfAbsent(block, block.getBlockData().clone());
    }

    private void remove(Player remover) {
        List<String> saved = plugin.getConfig().getStringList(CONFIG_PATH);
        if (!plugin.getConfig().getBoolean(ACTIVE_PATH, false) && saved.isEmpty()) {
            remover.sendMessage(ChatColor.RED + "Es gibt keinen aktiven Bedrock-Kasten.");
            return;
        }

        for (String record : saved) {
            String[] parts = record.split("\\|", 5);
            if (parts.length != 5) continue;
            try {
                World world = Bukkit.getWorld(UUID.fromString(parts[0]));
                if (world == null) continue;
                int x = Integer.parseInt(parts[1]);
                int y = Integer.parseInt(parts[2]);
                int z = Integer.parseInt(parts[3]);
                BlockData data = Bukkit.createBlockData(parts[4]);
                world.getBlockAt(x, y, z).setBlockData(data, false);
            } catch (IllegalArgumentException exception) {
                plugin.getLogger().warning("Konnte einen gespeicherten Kasten-Block nicht wiederherstellen: " + record);
            }
        }

        plugin.getConfig().set(CONFIG_PATH, null);
        plugin.getConfig().set(ACTIVE_PATH, false);
        plugin.saveConfig();
        Location destination = remover.getLocation();
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.teleport(destination);
            player.sendTitle(ChatColor.AQUA + "Bedrock Kasten",
                    ChatColor.GRAY + "Wurde entfernt – alle wurden teleportiert!", 10, 70, 20);
        }
        remover.sendMessage(ChatColor.GREEN + "Bedrock-Kasten wurde entfernt.");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("wrathsmp.bedrockkasten.admin")) return List.of();
        if (command.getName().equalsIgnoreCase("BedrockKasten") && args.length == 1) {
            return "create".startsWith(args[0].toLowerCase()) ? List.of("Create") : List.of();
        }
        if (command.getName().equalsIgnoreCase("BedrockKasten") && args.length == 2
                && args[0].equalsIgnoreCase("create")) {
            List<String> matches = new ArrayList<>();
            for (int size : SIZES) {
                String value = String.valueOf(size);
                if (value.startsWith(args[1])) matches.add(value);
            }
            return matches;
        }
        return List.of();
    }
}
