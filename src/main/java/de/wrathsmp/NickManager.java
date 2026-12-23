package de.wrathsmp;

import com.destroystokyo.paper.profile.PlayerProfile;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class NickManager implements CommandExecutor, TabCompleter, Listener {
    private static final List<String> RANDOM_NAMES = List.of(
            "Notch", "jeb_", "Dinnerbone", "Technoblade", "Dream", "GeorgeNotFound",
            "Sapnap", "TommyInnit", "BadBoyHalo", "CaptainSparklez", "Grian",
            "MumboJumbo", "iskall85", "Shubble", "Skeppy", "A6d", "Antfrost",
            "Awesamdude", "Punz", "Ranboo", "Tubbo", "WilburSoot", "Philza",
            "Fruitberries", "Illumina", "TapL", "Hannahxxrose", "Purpled",
            "Smallishbeans", "LDShadowLady", "BdoubleO100"
    );

    private final JavaPlugin plugin;

    public NickManager(JavaPlugin plugin) {
        this.plugin = plugin;
        plugin.getConfig().addDefault("nick.skip", new ArrayList<String>());
        plugin.getConfig().addDefault("nick.players", new java.util.LinkedHashMap<String, String>());
        plugin.getConfig().options().copyDefaults(true);
        plugin.saveConfig();
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    private List<String> skipped() {
        return plugin.getConfig().getStringList("nick.skip");
    }

    private String savedNick(UUID uuid) {
        return plugin.getConfig().getString("nick.players." + uuid);
    }

    private void saveNick(Player player, String name) {
        plugin.getConfig().set("nick.players." + player.getUniqueId(), name);
        plugin.saveConfig();
    }

    private void applyNick(Player target, String accountName) {
        if (!accountName.matches("[A-Za-z0-9_]{1,16}")) {
            target.sendMessage(color("&cUngültiger Minecraft-Spielername."));
            return;
        }

        target.sendMessage(color("&7Lade Skin von &e" + accountName + "&7..."));
        PlayerProfile source = Bukkit.createProfile(accountName);
        source.update().whenComplete((updated, error) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (!target.isOnline()) return;
            if (error != null || updated == null || updated.getTextures().getSkin() == null) {
                target.sendMessage(color("&cDer Spieler oder sein Skin konnte nicht gefunden werden."));
                return;
            }

            // Keep the real account UUID/name: permissions, OP, hearts and player data stay intact.
            PlayerProfile ownProfile = Bukkit.createProfile(target.getUniqueId(), target.getName());
            ownProfile.setTextures(updated.getTextures());
            target.setPlayerProfile(ownProfile);
            target.setDisplayName(accountName);
            target.setPlayerListName(accountName);
            saveNick(target, accountName);
            target.sendMessage(color("&6WrathSMP &8» &aDein Nickname ist jetzt &e" + accountName + "&a."));
        }));
    }

    private void removeNick(Player target) {
        plugin.getConfig().set("nick.players." + target.getUniqueId(), null);
        plugin.saveConfig();
        target.setDisplayName(target.getName());
        target.setPlayerListName(target.getName());
        // Restore the player's own account profile without changing their UUID.
        PlayerProfile own = Bukkit.createProfile(target.getUniqueId(), target.getName());
        own.update().whenComplete((updated, error) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (target.isOnline() && error == null && updated != null) {
                target.setPlayerProfile(updated);
            }
        }));
        target.sendMessage(color("&6WrathSMP &8» &aDein Nickname wurde entfernt."));
    }

    private String randomName() {
        return RANDOM_NAMES.get(ThreadLocalRandom.current().nextInt(RANDOM_NAMES.size()));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        String nick = savedNick(event.getPlayer().getUniqueId());
        if (nick != null && !nick.isBlank()) {
            applyNick(event.getPlayer(), nick);
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("wrathsmp.nick.admin")) return List.of();
        if (args.length == 1) {
            List<String> options = new ArrayList<>(List.of("random", "remove", "skip"));
            for (Player p : Bukkit.getOnlinePlayers()) options.add(p.getName());
            return options.stream().filter(s -> s.toLowerCase().startsWith(args[0].toLowerCase())).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("random")) return List.of("@a");
        if (args.length == 2 && (args[0].equalsIgnoreCase("remove") || args[0].equalsIgnoreCase("skip"))) {
            List<String> options = new ArrayList<>();
            options.add("@a");
            for (Player p : Bukkit.getOnlinePlayers()) options.add(p.getName());
            return options.stream().filter(s -> s.toLowerCase().startsWith(args[1].toLowerCase())).toList();
        }
        return List.of();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("wrathsmp.nick.admin")) {
            sender.sendMessage(color("&cKeine Berechtigung."));
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage(color("&e/nick <Spielername>"));
            sender.sendMessage(color("&e/nick random"));
            sender.sendMessage(color("&e/nick random @a"));
            sender.sendMessage(color("&e/nick remove <Spieler|@a>"));
            sender.sendMessage(color("&e/nick skip <Spieler>"));
            return true;
        }

        if (args[0].equalsIgnoreCase("remove")) {
            if (args.length < 2) {
                sender.sendMessage(color("&cBenutzung: /nick remove <Spieler|@a>"));
                return true;
            }
            if (args[1].equalsIgnoreCase("@a")) {
                for (Player online : Bukkit.getOnlinePlayers()) removeNick(online);
                sender.sendMessage(color("&aNicknames von allen Online-Spielern werden entfernt."));
            } else {
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) sender.sendMessage(color("&cSpieler muss online sein."));
                else removeNick(target);
            }
            return true;
        }

        if (args[0].equalsIgnoreCase("skip")) {
            if (args.length < 2) {
                sender.sendMessage(color("&cBenutzung: /nick skip <Spieler>"));
                return true;
            }
            String name = args[1];
            List<String> list = new ArrayList<>(skipped());
            if (list.removeIf(value -> value.equalsIgnoreCase(name))) {
                sender.sendMessage(color("&a" + name + " wird bei /nick random @a wieder berücksichtigt."));
            } else {
                list.add(name);
                sender.sendMessage(color("&e" + name + " wird bei /nick random @a übersprungen."));
            }
            plugin.getConfig().set("nick.skip", list);
            plugin.saveConfig();
            return true;
        }

        if (args[0].equalsIgnoreCase("random")) {
            if (args.length > 1 && args[1].equalsIgnoreCase("@a")) {
                int changed = 0;
                for (Player online : Bukkit.getOnlinePlayers()) {
                    if (skipped().stream().anyMatch(name -> name.equalsIgnoreCase(online.getName()))) continue;
                    applyNick(online, randomName());
                    changed++;
                }
                sender.sendMessage(color("&aRandom-Nickname werden für &e" + changed + " &aSpieler geladen."));
                return true;
            }
            if (!(sender instanceof Player player)) {
                sender.sendMessage(color("&cKonsole: Benutze /nick random @a."));
                return true;
            }
            applyNick(player, randomName());
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(color("&cDieser Befehl kann nur ein Spieler für sich selbst nutzen."));
            return true;
        }
        applyNick(player, args[0]);
        return true;
    }
}
