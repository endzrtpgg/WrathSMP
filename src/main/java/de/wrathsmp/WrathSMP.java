package de.wrathsmp;
import org.bukkit.plugin.java.JavaPlugin;
public final class WrathSMP extends JavaPlugin {
 @Override public void onEnable() {
  KitManager kits = new KitManager(this);
  ImmortalManager immortals = new ImmortalManager(this);
  getServer().getPluginManager().registerEvents(kits, this);
  getServer().getPluginManager().registerEvents(immortals, this);
  getCommand("kits").setExecutor(kits);
  getCommand("kit").setExecutor(kits);
  getCommand("immortal").setExecutor(immortals);
  getLogger().info("WrathSMP enabled.");
 }
}