package de.wrathsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import com.destroystokyo.paper.profile.PlayerProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class NickManager implements CommandExecutor {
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
        plugin.getConfig().options().copyDefaults(true);
        plugin.saveConfig();
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    private List<String> skipped() {
        return plugin.getConfig().getStringList("nick.skip");
    }

    private void applyNick(Player target, String accountName) {
        if (!accountName.matches("[A-Za-z0-9_]{1,16}")) {
            target.sendMessage(color("&cUngültiger Minecraft-Spielername."));
            return;
        }

        target.sendMessage(color("&7Lade Skin von &e" + accountName + "&7..."));
        PlayerProfile profile = Bukkit.createProfile(accountName);
        profile.update().whenComplete((updated, error) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (!target.isOnline()) return;
            if (error != null || updated == null || updated.getTextures().getSkin() == null) {
                target.sendMessage(color("&cDer Spieler oder sein Skin konnte nicht gefunden werden."));
                return;
            }
            target.setPlayerProfile(updated);
            target.setDisplayName(color("&e" + accountName));
            target.setPlayerListName(color("&e" + accountName));
            target.sendMessage(color("&6WrathSMP &8» &aDein Nickname ist jetzt &e" + accountName
                    + "&a und der passende Skin wurde geladen."));
        }));
    }

    private String randomName() {
        return RANDOM_NAMES.get(ThreadLocalRandom.current().nextInt(RANDOM_NAMES.size()));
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
            sender.sendMessage(color("&e/nick skip <Spieler>"));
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
                sender.sendMessage(color("&aRandom-Nickname werden für &e" + changed
                        + " &aSpieler geladen."));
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
