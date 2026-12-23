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
 private final JavaPlugin plugin; private final File file; private final YamlConfiguration data;
 private final Map<UUID,String> naming=new HashMap<>();
 private String col(String s){return ChatColor.translateAlternateColorCodes('&',s);}
 public KitManager(JavaPlugin p){plugin=p;file=new File(p.getDataFolder(),"kits.yml");data=YamlConfiguration.loadConfiguration(file);}
 private void save(){try{data.save(file);}catch(IOException e){plugin.getLogger().severe(e.getMessage());}}
 private List<String> names(){var sec=data.getConfigurationSection("kits");if(sec==null)return new ArrayList<>();return new ArrayList<>(sec.getKeys(false));}
 private ItemStack item(Material m,String title,String... lore){ItemStack i=new ItemStack(m);ItemMeta x=i.getItemMeta();x.setDisplayName(col(title));x.setLore(Arrays.stream(lore).map(this::col).toList());i.setItemMeta(x);return i;}
 private void open(Player p,int page){
  List<String> all=names();int pages=Math.max(1,(all.size()+44)/45);page=Math.max(0,Math.min(page,pages-1));
  Inventory inv=Bukkit.createInventory(null,54,col("&8WrathSMP &7- &eKits &8("+ (page+1)+")"));
  for(int n=0;n<45;n++){int idx=page*45+n;if(idx>=all.size())break;inv.setItem(n,item(Material.CHEST,"&6"+all.get(idx),"&7Klicken zum Erhalten"));}
  inv.setItem(45,item(Material.ARROW,"&eVorherige Seite"));inv.setItem(46,item(Material.NETHER_STAR,"&aKit erstellen","&7Admin: Inventar speichern"));
  inv.setItem(47,item(Material.ENDER_CHEST,"&eVerwalten"));inv.setItem(48,item(Material.BARRIER,"&cSchließen"));
  inv.setItem(49,item(Material.PAPER,"&fSeite &e"+(page+1)+"&7/&e"+pages));inv.setItem(50,item(Material.ARROW,"&eNächste Seite"));p.openInventory(inv);
 }
 private void give(Player p,String name){List<?> items=data.getList("kits."+name);if(items==null){p.sendMessage(col("&cKit nicht gefunden."));return;}for(Object o:items)if(o instanceof ItemStack i){var overflow=p.getInventory().addItem(i.clone());overflow.values().forEach(x->p.getWorld().dropItemNaturally(p.getLocation(),x));}p.sendMessage(col("&6WrathSMP &8» &aDu hast das Kit &e"+name+" &aerhalten!"));}
 public boolean onCommand(CommandSender s,Command c,String l,String[] a){
  if(c.getName().equalsIgnoreCase("kits")){if(s instanceof Player p)open(p,0);else s.sendMessage("Players only.");return true;}
  if(a.length==0){s.sendMessage("/kit create <name> | delete <name> | give <spieler> <name> | list");return true;}
  if(a[0].equalsIgnoreCase("list")){s.sendMessage("Kits: "+String.join(", ",names()));return true;}
  if(!s.hasPermission("wrathsmp.kits.admin")){s.sendMessage(col("&cKeine Berechtigung."));return true;}
  if(a[0].equalsIgnoreCase("create")&&a.length>1&&s instanceof Player p){data.set("kits."+a[1],Arrays.asList(p.getInventory().getContents().clone()));save();s.sendMessage(col("&aKit erstellt."));return true;}
  if(a[0].equalsIgnoreCase("delete")&&a.length>1){data.set("kits."+a[1],null);save();s.sendMessage(col("&aKit gelöscht."));return true;}
  if(a[0].equalsIgnoreCase("give")&&a.length>2){Player p=Bukkit.getPlayerExact(a[1]);if(p!=null)give(p,a[2]);else s.sendMessage(col("&cSpieler nicht online."));return true;}
  s.sendMessage(col("&cUngültiger Befehl."));return true;
 }
 @EventHandler public void click(InventoryClickEvent e){
  if(!(e.getWhoClicked() instanceof Player p))return;String title=e.getView().getTitle();if(!title.startsWith(col("&8WrathSMP &7- &eKits")))return;
  e.setCancelled(true);if(e.getClickedInventory()!=e.getView().getTopInventory())return;
  int page=0;try{page=Integer.parseInt(title.substring(title.lastIndexOf('(')+1,title.lastIndexOf(')')))-1;}catch(Exception ignored){}
  int slot=e.getRawSlot();if(slot<45&&slot>=0){List<String> all=names();int idx=page*45+slot;if(idx<all.size())give(p,all.get(idx));}
  else if(slot==45)open(p,page-1);else if(slot==46){if(!p.hasPermission("wrathsmp.kits.admin"))return;naming.put(p.getUniqueId(),"create");p.closeInventory();p.sendMessage(col("&aKitname in den Chat schreiben (cancel zum Abbrechen)."));}
  else if(slot==48)p.closeInventory();else if(slot==50)open(p,page+1);
 }
 @EventHandler public void drag(InventoryDragEvent e){if(e.getView().getTitle().startsWith(col("&8WrathSMP &7- &eKits")))e.setCancelled(true);}
 @EventHandler public void chat(org.bukkit.event.player.AsyncPlayerChatEvent e){if(naming.remove(e.getPlayer().getUniqueId())==null)return;e.setCancelled(true);String name=e.getMessage().trim();Bukkit.getScheduler().runTask(plugin,()->{Player p=e.getPlayer();if(name.equalsIgnoreCase("cancel"))return;if(!name.matches("[A-Za-z0-9_-]{1,24}")){p.sendMessage(col("&cUngültiger Kitname."));return;}data.set("kits."+name,Arrays.asList(p.getInventory().getContents().clone()));save();p.sendMessage(col("&aKit "+name+" erstellt."));});}
}