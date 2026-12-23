package de.wrathsmp;
import org.bukkit.plugin.java.JavaPlugin;
public final class WrathSMP extends JavaPlugin {
 @Override public void onEnable() {
  KitManager kits = new KitManager(this);
  ImmortalManager immortals = new ImmortalManager(this);
  NickManager nicknames = new NickManager(this);
  BedrockKastenManager bedrockKasten = new BedrockKastenManager(this);
  getServer().getPluginManager().registerEvents(kits, this);
  getServer().getPluginManager().registerEvents(immortals, this);
  getServer().getPluginManager().registerEvents(nicknames, this);
  getCommand("kits").setExecutor(kits);
  getCommand("kit").setExecutor(kits);
  getCommand("immortal").setExecutor(immortals);
  getCommand("nick").setExecutor(nicknames);
  getCommand("nick").setTabCompleter(nicknames);
  getCommand("BedrockKasten").setExecutor(bedrockKasten);
  getCommand("BedrockKasten").setTabCompleter(bedrockKasten);
  getCommand("RemoveBedrockKasten").setExecutor(bedrockKasten);
  getLogger().info("WrathSMP enabled.");
 }
}