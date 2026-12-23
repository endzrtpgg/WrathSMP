package de.wrathsmp;

import com.destroystokyo.paper.profile.PlayerProfile;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Team;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class NickManager implements CommandExecutor, TabCompleter, Listener {
    private static final List<String> SKIN_ACCOUNTS = List.of(
            "Notch", "jeb_", "Dinnerbone", "Grumm", "Technoblade",
            "Dream", "GeorgeNotFound", "Sapnap", "BadBoyHalo", "Skeppy",
            "TommyInnit", "Tubbo", "Philza", "CaptainSparklez", "Grian",
            "MumboJumbo", "iskall85", "Xisuma", "EthosLab", "GoodTimesWithScar",
            "PearlescentMoon", "SmallishBeans", "SolidarityGaming", "Rendog",
            "FalseSymmetry", "BdoubleO100", "ImpulseSV", "TangoTek", "Zedaph",
            "Welsknight", "VintageBeef", "Docm77", "MHF_Pig", "MHF_Creeper",
            "MHF_Steve", "MHF_Alex", "MHF_Enderman", "MHF_Villager",
            "MHF_Skeleton", "MHF_Blaze", "MHF_Ghast", "MHF_Spider",
            "MHF_Zombie", "MHF_Cow", "MHF_Chicken", "MHF_Sheep"
    );
    private static final List<String> PREFIXES = List.of(
            "Aero", "Aqua", "Arko", "Astra", "Bambi", "Bex", "Blaze", "Bora", "Byte", "Cali",
            "Cleo", "Cloud", "Coda", "Cosmo", "Daro", "Dexo", "Drift", "Echo", "Elio", "Ember",
            "Enzo", "Fable", "Faro", "Fenix", "Flare", "Flux", "Frost", "Gala", "Glitch", "Halo",
            "Haku", "Haze", "Hexa", "Indi", "Ivo", "Juno", "Kairo", "Keno", "Koda", "Kovu",
            "Lumi", "Lyra", "Mako", "Mavi", "Mika", "Milo", "Misty", "Navi", "Neo", "Nero",
            "Niko", "Nori", "Nova", "Onyx", "Pixel", "Quill", "Ravi", "Rayo", "Riven", "Rumi",
            "Sage", "Sora", "Suki", "Taro", "Tavi", "Vega", "Vex", "Wisp", "Xeno", "Yuki", "Zeno"
    );
    private static final List<String> SUFFIXES = List.of(
            "byte", "craft", "dash", "drip", "echo", "fall", "flare", "flow", "fox", "fury",
            "glow", "hive", "jolt", "jump", "leaf", "loop", "lunar", "lynx", "mint", "moon",
            "moss", "nova", "orbit", "panda", "peak", "pulse", "quest", "rain", "rune", "shift",
            "sky", "spark", "stone", "storm", "sun", "swift", "tide", "trail", "vibe", "void",
            "wave", "wing", "wolf", "zen", "zone", "berry", "bloom", "comet", "dawn", "frost",
            "pixel", "river", "shadow", "solar", "willow", "winter", "zephyr"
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

    private String path(UUID uuid) {
        return "nick.players." + uuid;
    }

    private String randomName() {
        String name = PREFIXES.get(ThreadLocalRandom.current().nextInt(PREFIXES.size()))
                + SUFFIXES.get(ThreadLocalRandom.current().nextInt(SUFFIXES.size()));
        if (name.length() > 16) name = name.substring(0, 16);
        return name;
    }

    private String randomSkinAccount() {
        return SKIN_ACCOUNTS.get(ThreadLocalRandom.current().nextInt(SKIN_ACCOUNTS.size()));
    }

    private void saveNick(Player player, String nick, String skinAccount) {
        plugin.getConfig().set(path(player.getUniqueId()), nick);
        plugin.getConfig().set("nick.skin-source." + player.getUniqueId(), skinAccount);
        plugin.saveConfig();
    }

    private void applyRandomNick(Player target) {
        applyRandomNick(target, randomSkinAccount());
    }

    private void applyRandomNick(Player target, String skinAccount) {
        String nick = randomName();
        target.sendMessage(color("&7Lade zufälligen Skin..."));
        loadAndApply(target, nick, skinAccount, true);
    }

    private void loadAndApply(Player target, String nick, String skinAccount, boolean announce) {
        PlayerProfile source = Bukkit.createProfile(skinAccount);
        source.update().whenComplete((updated, error) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (!target.isOnline()) return;
            if (error != null || updated == null || updated.getTextures().getSkin() == null) {
                target.sendMessage(color("&cDer Skin-Account " + skinAccount + " konnte nicht geladen werden. Bitte erneut versuchen."));
                return;
            }

            // The real UUID is retained, so permissions, OP status and player data are untouched.
            PlayerProfile nickProfile = Bukkit.createProfile(target.getUniqueId(), nick);
            nickProfile.setTextures(updated.getTextures());
            target.setPlayerProfile(nickProfile);
            target.setDisplayName(nick);
            target.setCustomName(nick);
            target.setCustomNameVisible(true);
            saveNick(target, nick, skinAccount);
            updateVisibleNames(target, nick);
            refreshPlayerInfo(target);

            if (announce) {
                target.sendMessage(color("&6WrathSMP &8» &aDein zufälliger Nickname ist jetzt &e" + nick + "&a."));
            }
        }));
    }

    private void updateVisibleNames(Player player, String nick) {
        String teamName = "wsh_" + player.getUniqueId().toString().replace("-", "").substring(0, 12);
        Team team = Bukkit.getScoreboardManager().getMainScoreboard().getTeam(teamName);
        Component shown = Component.text(nick);
        if (team != null) {
            shown = team.prefix().append(Component.text(nick)).append(team.suffix());
            // Keep the normal overhead nametag visible; NEVER made every nicked player invisible.
            team.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.ALWAYS);
            player.setCustomName(LegacyComponentSerializer.legacySection().serialize(shown));
        }
        player.setPlayerListName(LegacyComponentSerializer.legacySection().serialize(shown));
    }

    private void refreshPlayerInfo(Player target) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!target.isOnline()) return;
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                if (viewer.equals(target)) continue;
                viewer.hidePlayer(plugin, target);
                viewer.showPlayer(plugin, target);
            }
        }, 1L);
    }

    private void removeNick(Player target) {
        String oldNick = plugin.getConfig().getString(path(target.getUniqueId()));
        if (oldNick != null) {
            String teamName = "wsh_" + target.getUniqueId().toString().replace("-", "").substring(0, 12);
            Team team = Bukkit.getScoreboardManager().getMainScoreboard().getTeam(teamName);
            if (team != null) team.removeEntry(oldNick);
        }
        plugin.getConfig().set(path(target.getUniqueId()), null);
        plugin.getConfig().set("nick.skin-source." + target.getUniqueId(), null);
        plugin.saveConfig();

        PlayerProfile own = Bukkit.createProfile(target.getUniqueId(), target.getName());
        own.update().whenComplete((updated, error) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (!target.isOnline()) return;
            if (error == null && updated != null) target.setPlayerProfile(updated);
            target.setDisplayName(target.getName());
            target.setCustomName(null);
            target.setCustomNameVisible(false);
            String teamName = "wsh_" + target.getUniqueId().toString().replace("-", "").substring(0, 12);
            Team team = Bukkit.getScoreboardManager().getMainScoreboard().getTeam(teamName);
            if (team != null) team.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.ALWAYS);
            target.setPlayerListName(null);
            refreshPlayerInfo(target);
            target.sendMessage(color("&6WrathSMP &8» &aDein Nickname wurde entfernt."));
        }));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        String nick = plugin.getConfig().getString(path(player.getUniqueId()));
        String skinAccount = plugin.getConfig().getString("nick.skin-source." + player.getUniqueId());
        if (nick != null && skinAccount != null) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline()) loadAndApply(player, nick, skinAccount, false);
            }, 10L);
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
            sender.sendMessage(color("&e/nick random"));
            sender.sendMessage(color("&e/nick random @a"));
            sender.sendMessage(color("&e/nick <Spielername>"));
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
                List<String> skinPool = new ArrayList<>(SKIN_ACCOUNTS);
                java.util.Collections.shuffle(skinPool);
                int count = 0;
                for (Player online : Bukkit.getOnlinePlayers()) {
                    if (skipped().stream().anyMatch(name -> name.equalsIgnoreCase(online.getName()))) continue;
                    // Use each skin at most once per batch when possible.
                    String skin = skinPool.get(count % skinPool.size());
                    applyRandomNick(online, skin);
                    count++;
                }
                sender.sendMessage(color("&aZufällige Nicknames und Skins werden für &e" + count + " &aSpieler geladen."));
                return true;
            }
            if (!(sender instanceof Player player)) {
                sender.sendMessage(color("&cKonsole: Benutze /nick random @a."));
                return true;
            }
            applyRandomNick(player);
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(color("&cDieser Befehl kann nur ein Spieler für sich selbst genutzt werden."));
            return true;
        }
        String nick = args[0];
        if (!nick.matches("[A-Za-z0-9_]{1,16}")) {
            sender.sendMessage(color("&cUngültiger Minecraft-Name."));
            return true;
        }
        loadAndApply(player, nick, nick, true);
        return true;
    }
}
