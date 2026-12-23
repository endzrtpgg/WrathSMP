package de.wrathsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.command.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.*;
import java.util.UUID;

public final class ImmortalManager implements Listener, CommandExecutor {
 private final JavaPlugin plugin;
 private final File file;
 private final YamlConfiguration data;

 public ImmortalManager(JavaPlugin plugin) {
  this.plugin = plugin;
  file = new File(plugin.getDataFolder(), "immortals.yml");
  data = YamlConfiguration.loadConfiguration(file);
 }

 private boolean has(UUID id) {
  return data.getBoolean("players." + id, false);
 }

 private void set(UUID id, boolean value) {
  data.set("players." + id, value);
  try {
   data.save(file);
  } catch (IOException e) {
   plugin.getLogger().severe(e.getMessage());
  }
 }

 @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
 public void damage(EntityDamageEvent e) {
  if (!(e.getEntity() instanceof Player p) || !has(p.getUniqueId())) return;

  // A Totem of Undying in either hand must keep vanilla behavior, including popping.
  if (isTotem(p.getInventory().getItemInMainHand())
      || isTotem(p.getInventory().getItemInOffHand())) {
   return;
  }

  // Immortal players can take damage, but their health may not fall below
  // half a heart (1.0 health point). Absorption hearts are consumed normally.
  double finalDamage = e.getFinalDamage();
  double allowedDamage = Math.max(0.0,
      p.getHealth() + p.getAbsorptionAmount() - 1.0);

  if (finalDamage > allowedDamage && finalDamage > 0.0) {
   double scale = allowedDamage / finalDamage;
   e.setDamage(e.getDamage() * scale);
  }
 }

 private boolean isTotem(ItemStack item) {
  return item != null && item.getType() == Material.TOTEM_OF_UNDYING;
 }

 public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
  if (!s.hasPermission("wrathsmp.immortal.admin")) {
   s.sendMessage(col("&cKeine Berechtigung."));
   return true;
  }
  if (a.length != 2 || !(a[0].equalsIgnoreCase("give") || a[0].equalsIgnoreCase("remove"))) {
   s.sendMessage(col("&e/Immortal give <spieler> oder /Immortal remove <spieler>"));
   return true;
  }
  Player p = Bukkit.getPlayerExact(a[1]);
  if (p == null) {
   s.sendMessage(col("&cSpieler muss online sein."));
   return true;
  }
  boolean enabled = a[0].equalsIgnoreCase("give");
  set(p.getUniqueId(), enabled);
  s.sendMessage(col(enabled ? "&a" + p.getName() + " ist jetzt immortal." : "&eImmortal entfernt: " + p.getName()));
  p.sendMessage(col(enabled ? "&6WrathSMP &8» &aDu bist jetzt immortal!" : "&6WrathSMP &8» &cDein Immortal-Status wurde entfernt."));
  return true;
 }

 private String col(String x) {
  return ChatColor.translateAlternateColorCodes('&', x);
 }
}
