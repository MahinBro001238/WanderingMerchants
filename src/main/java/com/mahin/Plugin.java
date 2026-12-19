package com.mahin;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.event.CitizensEnableEvent;
import net.citizensnpcs.api.event.NPCRightClickEvent;
import net.citizensnpcs.api.npc.MetadataStore;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.trait.FollowTrait;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.citizensnpcs.trait.LookClose;
import org.bukkit.entity.Entity;
import java.util.Scanner;
import net.citizensnpcs.trait.SkinTrait;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import net.citizensnpcs.trait.TargetableTrait;
import net.citizensnpcs.trait.waypoint.Waypoints;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.Sound;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.EntityType;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.entity.LivingEntity;
import java.io.File;
import java.nio.file.Files;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import org.bukkit.scheduler.BukkitTask;
import java.util.Random;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import me.gypopo.economyshopgui.api.EconomyShopGUIHook;
import me.gypopo.economyshopgui.providers.EconomyProvider;
public class Plugin extends JavaPlugin implements Listener {
    private Map<String, BukkitTask> tasks = new HashMap<>();
    private long MerchantDespawnCheckFrequency;
    private long SellGUIPermissionRevokeDelay;
    private boolean SuppressMerchantDeathMessage;
    private Component NoPermissionMessage;
    private Component ItemCraftingNotAllowedMessage;
    private List<String> SpawnEventCommands = null;
    private List<String> DespawnEventCommands = null;
    private List<String> DeathEventCommands = null;
    private List<String> ClickEventCommands = null;
    private List<String> ClaimEventCommands = null;
    private List<String> HealEventCommands = null;
    private List<String> ItemCraftEventCommands = null;
    private List<String> FollowStartEventCommands = null;
    private List<String> FollowStopEventCommands = null;
    private NamespacedKey MerchantItemKey = new NamespacedKey(this, "merchant_item");
    private List<ItemConfiguration> items = new ArrayList<>();
    private NamespacedKey InteractionMenuItemKey = new NamespacedKey(this, "interaction_menu_item");
    private List<MerchantConfiguration> merchants = new ArrayList<>();
    private List<WorldConfiguration> worlds = new ArrayList<>();
    private String UpdateStatus;
    private Random RandomInstance = new Random();
    private List<String> ItemIds = new ArrayList<>();
    private List<String> MerchantIds = new ArrayList<>();
    private List<String> WorldNames = new ArrayList<>();
    private void ExecuteEventCommands(List<String> commands, Map<String, String> placeholders) {
        if (commands != null) {
            for (String command : commands) {
                for (Map.Entry<String, String> placeholder : placeholders.entrySet()) {
                    command = command.replace("%" + placeholder.getKey() + "%", placeholder.getValue());
                }
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
            }
        }
    }
    private ItemStack CreateItem(Material material, Component name, List<Component> lore, String CustomModelData, NamespacedKey ItemKey, String key) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name);
        if (lore != null) {
            meta.lore(lore);
        }
        if (CustomModelData != null) {
            CustomModelDataComponent ItemCustomModelData = meta.getCustomModelDataComponent();
            ItemCustomModelData.setStrings(List.of(CustomModelData));
            meta.setCustomModelDataComponent(ItemCustomModelData);
        }
        if (ItemKey != null && key != null) {
            meta.getPersistentDataContainer().set(ItemKey, PersistentDataType.STRING, key);
        }
        item.setItemMeta(meta);
        return item;
    }
    private class ItemConfiguration {
        public String id;
        public Component name;
        public List<Component> lore;
        public String CustomModelData;
        public ItemStack item;
        public List<String> RecipeShape;
        public ConfigurationSection RecipeIngredients;
        public Inventory ItemCraftingRecipeGUI;
        public List<String> worlds;
        public ItemConfiguration(String id, Component name, List<Component> lore, String CustomModelData, List<String> RecipeShape, ConfigurationSection RecipeIngredients, List<String> worlds) {
            this.id = id;
            this.name = name;
            this.lore = lore;
            this.CustomModelData = CustomModelData;
            this.RecipeShape = RecipeShape;
            this.RecipeIngredients = RecipeIngredients;
            this.worlds = worlds;
            this.item = CreateItem(Material.ENCHANTED_BOOK, name, lore, CustomModelData, MerchantItemKey, id);
            this.ItemCraftingRecipeGUI = Bukkit.createInventory(new InventoryOwner("Wandering Merchants Item Crafting GUI"), 45, name);
            for (int i=0; i<3; i++) {
                String LetterRow = RecipeShape.get(i);
                for (int j=0; j<3; j++) {
                    char letter = LetterRow.charAt(j);
                    if (letter != ' ') {
                        this.ItemCraftingRecipeGUI.setItem(12 + i*9 + j, CreateItem(Material.valueOf(RecipeIngredients.getString(Character.toString(letter))), null, null, null, null, null));
                    }
                }
            }
            ShapedRecipe ItemCraftingRecipe = new ShapedRecipe(new NamespacedKey(Plugin.this, id), this.item);
            ItemCraftingRecipe.shape(RecipeShape.get(0), RecipeShape.get(1), RecipeShape.get(2));
            for (String ingredient: RecipeIngredients.getKeys(false)) {
                ItemCraftingRecipe.setIngredient(ingredient.charAt(0), Material.valueOf(RecipeIngredients.getString(ingredient)));
            }
            Bukkit.addRecipe(ItemCraftingRecipe);
        }
    }
    private ItemConfiguration GetItemConfiguration(String id) {
        for (int i=0; i<items.size(); i++) {
            ItemConfiguration ItemConfiguration = items.get(i);
            if (ItemConfiguration.id.equals(id)) {
                return ItemConfiguration;
            }
        }
        return null;
    }
    private class MerchantConfiguration {
        public String id;
        public String name;
        public String SkinValue;
        public String SkinSignature;
        public Component SpawnText;
        public boolean glow;
        public int SpawnRadius;
        public int DespawnTime;
        public String ClaimType;
        public List<String> items;
        public double ClaimCost;
        public int UnclaimedLostDistance;
        public Component UnclaimedInteractionDialogue;
        public Component ItemClaimDialogue;
        public Component IncorrectItemDialogue;
        public Component MoneyClaimDialogue;
        public Component InsufficientMoneyDialogue;
        public Component UnclaimedFollowDialogue;
        public Component UnclaimedUnfollowDialogue;
        public Component UnclaimedStuckDialogue;
        public Component UnclaimedLostDialogue;
        public Component UnclaimedHealDialogue;
        public Component UnclaimedIcorrectFoodItemDialogue;
        public Component UnclaimedFullHealthDialogue;
        public Component UnclaimedIncorrectFoodItemWhenFullHealthDialogue;
        public String UnclaimedShop;
        public String UnclaimedInteractionIconMaterial;
        public Component UnclaimedInteractionIconName;
        public List<Component> UnclaimedInteractionIconLore;
        public String UnclaimedInteractionIconCustomModelData;
        public ItemStack UnclaimedInteractionIcon;
        public String UnclaimedShopIconMaterial;
        public Component UnclaimedShopIconName;
        public List<Component> UnclaimedShopIconLore;
        public String UnclaimedShopIconCustomModelData;
        public ItemStack UnclaimedShopIcon;
        public String UnclaimedSellGUIIconMaterial;
        public Component UnclaimedSellGUIIconName;
        public List<Component> UnclaimedSellGUIIconLore;
        public String UnclaimedSellGUIIconCustomModelData;
        public ItemStack UnclaimedSellGUIIcon;
        public String ItemIconMaterial;
        public Component ItemIconName;
        public List<Component> ItemIconLore;
        public String ItemIconCustomModelData;
        public ItemStack ItemIcon;
        public String MoneyIconMaterial;
        public Component MoneyIconName;
        public List<Component> MoneyIconLore;
        public String MoneyIconCustomModelData;
        public ItemStack MoneyIcon;
        public String UnclaimedFollowIconMaterial;
        public Component UnclaimedFollowIconName;
        public List<Component> UnclaimedFollowIconLore;
        public String UnclaimedFollowIconCustomModelData;
        public ItemStack UnclaimedFollowIcon;
        public String UnclaimedAlreadyFollowingIconMaterial;
        public Component UnclaimedAlreadyFollowingIconName;
        public List<Component> UnclaimedAlreadyFollowingIconLore;
        public String UnclaimedAlreadyFollowingIconCustomModelData;
        public ItemStack UnclaimedAlreadyFollowingIcon;
        public String UnclaimedUnfollowIconMaterial;
        public Component UnclaimedUnfollowIconName;
        public List<Component> UnclaimedUnfollowIconLore;
        public String UnclaimedUnfollowIconCustomModelData;
        public ItemStack UnclaimedUnfollowIcon;
        public Map<Integer, String> UnclaimedInteractionMenu;
        public int ClaimedLostDistance;
        public Component ClaimedInteractionDialogue;
        public Component ClaimedFollowDialogue;
        public Component ClaimedUnfollowDialogue;
        public Component ClaimedStuckDialogue;
        public Component ClaimedLostDialogue;
        public Component ClaimedHealDialogue;
        public Component ClaimedIcorrectFoodItemDialogue;
        public Component ClaimedFullHealthDialogue;
        public Component ClaimedIncorrectFoodItemWhenFullHealthDialogue;
        public String ClaimedShop;
        public String ClaimedInteractionIconMaterial;
        public Component ClaimedInteractionIconName;
        public List<Component> ClaimedInteractionIconLore;
        public String ClaimedInteractionIconCustomModelData;
        public ItemStack ClaimedInteractionIcon;
        public String ClaimedShopIconMaterial;
        public Component ClaimedShopIconName;
        public List<Component> ClaimedShopIconLore;
        public String ClaimedShopIconCustomModelData;
        public ItemStack ClaimedShopIcon;
        public String ClaimedSellGUIIconMaterial;
        public Component ClaimedSellGUIIconName;
        public List<Component> ClaimedSellGUIIconLore;
        public String ClaimedSellGUIIconCustomModelData;
        public ItemStack ClaimedSellGUIIcon;
        public String ClaimedFollowIconMaterial;
        public Component ClaimedFollowIconName;
        public List<Component> ClaimedFollowIconLore;
        public String ClaimedFollowIconCustomModelData;
        public ItemStack ClaimedFollowIcon;
        public String ClaimedAlreadyFollowingIconMaterial;
        public Component ClaimedAlreadyFollowingIconName;
        public List<Component> ClaimedAlreadyFollowingIconLore;
        public String ClaimedAlreadyFollowingIconCustomModelData;
        public ItemStack ClaimedAlreadyFollowingIcon;
        public String ClaimedUnfollowIconMaterial;
        public Component ClaimedUnfollowIconName;
        public List<Component> ClaimedUnfollowIconLore;
        public String ClaimedUnfollowIconCustomModelData;
        public ItemStack ClaimedUnfollowIcon;
        public Map<Integer, String> ClaimedInteractionMenu;
        public MerchantConfiguration(
                String id, String name, String SkinValue, String SkinSignature, Component SpawnText, boolean glow, int SpawnRadius, int DespawnTime, String ClaimType, List<String> items, double ClaimCost,
                int UnclaimedLostDistance,
                Component UnclaimedInteractionDialogue, Component ItemClaimDialogue, Component IncorrectItemDialogue, Component MoneyClaimDialogue, Component InsufficientMoneyDialogue, Component UnclaimedFollowDialogue, Component UnclaimedUnfollowDialogue, Component UnclaimedStuckDialogue, Component UnclaimedLostDialogue, Component UnclaimedHealDialogue, Component UnclaimedIcorrectFoodItemDialogue, Component UnclaimedFullHealthDialogue, Component UnclaimedIncorrectFoodItemWhenFullHealthDialogue,
                String UnclaimedShop,
                String UnclaimedInteractionIconMaterial, Component UnclaimedInteractionIconName, List<Component> UnclaimedInteractionIconLore, String UnclaimedInteractionIconCustomModelData,
                String UnclaimedShopIconMaterial, Component UnclaimedShopIconName, List<Component> UnclaimedShopIconLore, String UnclaimedShopIconCustomModelData,
                String UnclaimedSellGUIIconMaterial, Component UnclaimedSellGUIIconName, List<Component> UnclaimedSellGUIIconLore, String UnclaimedSellGUIIconCustomModelData,
                String ItemIconMaterial, Component ItemIconName, List<Component> ItemIconLore, String ItemIconCustomModelData,
                String MoneyIconMaterial, Component MoneyIconName, List<Component> MoneyIconLore, String MoneyIconCustomModelData,
                String UnclaimedFollowIconMaterial, Component UnclaimedFollowIconName, List<Component> UnclaimedFollowIconLore, String UnclaimedFollowIconCustomModelData,
                String UnclaimedAlreadyFollowingIconMaterial, Component UnclaimedAlreadyFollowingIconName, List<Component> UnclaimedAlreadyFollowingIconLore, String UnclaimedAlreadyFollowingIconCustomModelData,
                String UnclaimedUnfollowIconMaterial, Component UnclaimedUnfollowIconName, List<Component> UnclaimedUnfollowIconLore, String UnclaimedUnfollowIconCustomModelData,
                Map<Integer, String> UnclaimedInteractionMenu,
                int ClaimedLostDistance,
                Component ClaimedInteractionDialogue, Component ClaimedFollowDialogue, Component ClaimedUnfollowDialogue, Component ClaimedStuckDialogue, Component ClaimedLostDialogue, Component ClaimedHealDialogue, Component ClaimedIcorrectFoodItemDialogue, Component ClaimedFullHealthDialogue, Component ClaimedIncorrectFoodItemWhenFullHealthDialogue,
                String ClaimedShop,
                String ClaimedInteractionIconMaterial, Component ClaimedInteractionIconName, List<Component> ClaimedInteractionIconLore, String ClaimedInteractionIconCustomModelData,
                String ClaimedShopIconMaterial, Component ClaimedShopIconName, List<Component> ClaimedShopIconLore, String ClaimedShopIconCustomModelData,
                String ClaimedSellGUIIconMaterial, Component ClaimedSellGUIIconName, List<Component> ClaimedSellGUIIconLore, String ClaimedSellGUIIconCustomModelData,
                String ClaimedFollowIconMaterial, Component ClaimedFollowIconName, List<Component> ClaimedFollowIconLore, String ClaimedFollowIconCustomModelData,
                String ClaimedAlreadyFollowingIconMaterial, Component ClaimedAlreadyFollowingIconName, List<Component> ClaimedAlreadyFollowingIconLore, String ClaimedAlreadyFollowingIconCustomModelData,
                String ClaimedUnfollowIconMaterial, Component ClaimedUnfollowIconName, List<Component> ClaimedUnfollowIconLore, String ClaimedUnfollowIconCustomModelData,
                Map<Integer, String> ClaimedInteractionMenu) {
            this.id = id;
            this.name = name;
            this.SkinValue = SkinValue;
            this.SkinSignature = SkinSignature;
            this.SpawnText = SpawnText;
            this.glow = glow;
            this.SpawnRadius = SpawnRadius;
            this.DespawnTime = DespawnTime;
            this.ClaimType = ClaimType;
            this.items = items;
            this.ClaimCost = ClaimCost;
            this.UnclaimedLostDistance = UnclaimedLostDistance;
            this.UnclaimedInteractionDialogue = UnclaimedInteractionDialogue;
            this.ItemClaimDialogue = ItemClaimDialogue;
            this.IncorrectItemDialogue = IncorrectItemDialogue;
            this.MoneyClaimDialogue = MoneyClaimDialogue;
            this.InsufficientMoneyDialogue = InsufficientMoneyDialogue;
            this.UnclaimedFollowDialogue = UnclaimedFollowDialogue;
            this.UnclaimedUnfollowDialogue = UnclaimedUnfollowDialogue;
            this.UnclaimedStuckDialogue = UnclaimedStuckDialogue;
            this.UnclaimedLostDialogue = UnclaimedLostDialogue;
            this.UnclaimedHealDialogue = UnclaimedHealDialogue;
            this.UnclaimedIcorrectFoodItemDialogue = UnclaimedIcorrectFoodItemDialogue;
            this.UnclaimedFullHealthDialogue = UnclaimedFullHealthDialogue;
            this.UnclaimedIncorrectFoodItemWhenFullHealthDialogue = UnclaimedIncorrectFoodItemWhenFullHealthDialogue;
            this.UnclaimedShop = UnclaimedShop;
            this.UnclaimedInteractionIconMaterial = UnclaimedInteractionIconMaterial;
            this.UnclaimedInteractionIconName = UnclaimedInteractionIconName;
            this.UnclaimedInteractionIconLore = UnclaimedInteractionIconLore;
            this.UnclaimedInteractionIconCustomModelData = UnclaimedInteractionIconCustomModelData;
            this.UnclaimedInteractionIcon = CreateItem(Material.valueOf(UnclaimedInteractionIconMaterial), UnclaimedInteractionIconName, UnclaimedInteractionIconLore, UnclaimedInteractionIconCustomModelData, InteractionMenuItemKey, "interaction_icon");
            this.UnclaimedShopIconMaterial = UnclaimedShopIconMaterial;
            this.UnclaimedShopIconName = UnclaimedShopIconName;
            this.UnclaimedShopIconLore = UnclaimedShopIconLore;
            this.UnclaimedShopIconCustomModelData = UnclaimedShopIconCustomModelData;
            this.UnclaimedShopIcon = CreateItem(Material.valueOf(UnclaimedShopIconMaterial), UnclaimedShopIconName, UnclaimedShopIconLore, UnclaimedShopIconCustomModelData, InteractionMenuItemKey, "shop_icon");
            this.UnclaimedSellGUIIconMaterial = UnclaimedSellGUIIconMaterial;
            this.UnclaimedSellGUIIconName = UnclaimedSellGUIIconName;
            this.UnclaimedSellGUIIconLore = UnclaimedSellGUIIconLore;
            this.UnclaimedSellGUIIconCustomModelData = UnclaimedSellGUIIconCustomModelData;
            this.UnclaimedSellGUIIcon = CreateItem(Material.valueOf(UnclaimedSellGUIIconMaterial), UnclaimedSellGUIIconName, UnclaimedSellGUIIconLore, UnclaimedSellGUIIconCustomModelData, InteractionMenuItemKey, "sellgui_icon");
            this.ItemIconMaterial = ItemIconMaterial;
            this.ItemIconName = ItemIconName;
            this.ItemIconLore = ItemIconLore;
            this.ItemIconCustomModelData = ItemIconCustomModelData;
            this.ItemIcon = CreateItem(Material.valueOf(ItemIconMaterial), ItemIconName, ItemIconLore, ItemIconCustomModelData, InteractionMenuItemKey, "item_icon");
            this.MoneyIconMaterial = MoneyIconMaterial;
            this.MoneyIconName = MoneyIconName;
            this.MoneyIconLore = MoneyIconLore;
            this.MoneyIconCustomModelData = MoneyIconCustomModelData;
            this.MoneyIcon = CreateItem(Material.valueOf(MoneyIconMaterial), MoneyIconName, MoneyIconLore, MoneyIconCustomModelData, InteractionMenuItemKey, "money_icon");
            this.UnclaimedFollowIconMaterial = UnclaimedFollowIconMaterial;
            this.UnclaimedFollowIconName = UnclaimedFollowIconName;
            this.UnclaimedFollowIconLore = UnclaimedFollowIconLore;
            this.UnclaimedFollowIconCustomModelData = UnclaimedFollowIconCustomModelData;
            this.UnclaimedFollowIcon = CreateItem(Material.valueOf(UnclaimedFollowIconMaterial), UnclaimedFollowIconName, UnclaimedFollowIconLore, UnclaimedFollowIconCustomModelData, InteractionMenuItemKey, "follow_icon");
            this.UnclaimedAlreadyFollowingIconMaterial = UnclaimedAlreadyFollowingIconMaterial;
            this.UnclaimedAlreadyFollowingIconName = UnclaimedAlreadyFollowingIconName;
            this.UnclaimedAlreadyFollowingIconLore = UnclaimedAlreadyFollowingIconLore;
            this.UnclaimedAlreadyFollowingIconCustomModelData = UnclaimedAlreadyFollowingIconCustomModelData;
            this.UnclaimedAlreadyFollowingIcon = CreateItem(Material.valueOf(UnclaimedAlreadyFollowingIconMaterial), UnclaimedAlreadyFollowingIconName, UnclaimedAlreadyFollowingIconLore, UnclaimedAlreadyFollowingIconCustomModelData, InteractionMenuItemKey, "already_following_icon");
            this.UnclaimedUnfollowIconMaterial = UnclaimedUnfollowIconMaterial;
            this.UnclaimedUnfollowIconName = UnclaimedUnfollowIconName;
            this.UnclaimedUnfollowIconLore = UnclaimedUnfollowIconLore;
            this.UnclaimedUnfollowIconCustomModelData = UnclaimedUnfollowIconCustomModelData;
            this.UnclaimedUnfollowIcon = CreateItem(Material.valueOf(UnclaimedUnfollowIconMaterial), UnclaimedUnfollowIconName, UnclaimedUnfollowIconLore, UnclaimedUnfollowIconCustomModelData, InteractionMenuItemKey, "unfollow_icon");
            this.UnclaimedInteractionMenu = UnclaimedInteractionMenu;
            this.ClaimedLostDistance = ClaimedLostDistance;
            this.ClaimedInteractionDialogue = ClaimedInteractionDialogue;
            this.ClaimedFollowDialogue = ClaimedFollowDialogue;
            this.ClaimedUnfollowDialogue = ClaimedUnfollowDialogue;
            this.ClaimedStuckDialogue = ClaimedStuckDialogue;
            this.ClaimedLostDialogue = ClaimedLostDialogue;
            this.ClaimedHealDialogue = ClaimedHealDialogue;
            this.ClaimedIcorrectFoodItemDialogue = ClaimedIcorrectFoodItemDialogue;
            this.ClaimedFullHealthDialogue = ClaimedFullHealthDialogue;
            this.ClaimedIncorrectFoodItemWhenFullHealthDialogue = ClaimedIncorrectFoodItemWhenFullHealthDialogue;
            this.ClaimedShop = ClaimedShop;
            this.ClaimedInteractionIconMaterial = ClaimedInteractionIconMaterial;
            this.ClaimedInteractionIconName = ClaimedInteractionIconName;
            this.ClaimedInteractionIconLore = ClaimedInteractionIconLore;
            this.ClaimedInteractionIconCustomModelData = ClaimedInteractionIconCustomModelData;
            this.ClaimedInteractionIcon = CreateItem(Material.valueOf(ClaimedInteractionIconMaterial), ClaimedInteractionIconName, ClaimedInteractionIconLore, ClaimedInteractionIconCustomModelData, InteractionMenuItemKey, "interaction_icon");
            this.ClaimedShopIconMaterial = ClaimedShopIconMaterial;
            this.ClaimedShopIconName = ClaimedShopIconName;
            this.ClaimedShopIconLore = ClaimedShopIconLore;
            this.ClaimedShopIconCustomModelData = ClaimedShopIconCustomModelData;
            this.ClaimedShopIcon = CreateItem(Material.valueOf(ClaimedShopIconMaterial), ClaimedShopIconName, ClaimedShopIconLore, ClaimedShopIconCustomModelData, InteractionMenuItemKey, "shop_icon");
            this.ClaimedSellGUIIconMaterial = ClaimedSellGUIIconMaterial;
            this.ClaimedSellGUIIconName = ClaimedSellGUIIconName;
            this.ClaimedSellGUIIconLore = ClaimedSellGUIIconLore;
            this.ClaimedSellGUIIconCustomModelData = ClaimedSellGUIIconCustomModelData;
            this.ClaimedSellGUIIcon = CreateItem(Material.valueOf(ClaimedSellGUIIconMaterial), ClaimedSellGUIIconName, ClaimedSellGUIIconLore, ClaimedSellGUIIconCustomModelData, InteractionMenuItemKey, "sellgui_icon");
            this.ClaimedFollowIconMaterial = ClaimedFollowIconMaterial;
            this.ClaimedFollowIconName = ClaimedFollowIconName;
            this.ClaimedFollowIconLore = ClaimedFollowIconLore;
            this.ClaimedFollowIconCustomModelData = ClaimedFollowIconCustomModelData;
            this.ClaimedFollowIcon = CreateItem(Material.valueOf(ClaimedFollowIconMaterial), ClaimedFollowIconName, ClaimedFollowIconLore, ClaimedFollowIconCustomModelData, InteractionMenuItemKey, "follow_icon");
            this.ClaimedAlreadyFollowingIconMaterial = ClaimedAlreadyFollowingIconMaterial;
            this.ClaimedAlreadyFollowingIconName = ClaimedAlreadyFollowingIconName;
            this.ClaimedAlreadyFollowingIconLore = ClaimedAlreadyFollowingIconLore;
            this.ClaimedAlreadyFollowingIconCustomModelData = ClaimedAlreadyFollowingIconCustomModelData;
            this.ClaimedAlreadyFollowingIcon = CreateItem(Material.valueOf(ClaimedAlreadyFollowingIconMaterial), ClaimedAlreadyFollowingIconName, ClaimedAlreadyFollowingIconLore, ClaimedAlreadyFollowingIconCustomModelData, InteractionMenuItemKey, "already_following_icon");
            this.ClaimedUnfollowIconMaterial = ClaimedUnfollowIconMaterial;
            this.ClaimedUnfollowIconName = ClaimedUnfollowIconName;
            this.ClaimedUnfollowIconLore = ClaimedUnfollowIconLore;
            this.ClaimedUnfollowIconCustomModelData = ClaimedUnfollowIconCustomModelData;
            this.ClaimedUnfollowIcon = CreateItem(Material.valueOf(ClaimedUnfollowIconMaterial), ClaimedUnfollowIconName, ClaimedUnfollowIconLore, ClaimedUnfollowIconCustomModelData, InteractionMenuItemKey, "unfollow_icon");
            this.ClaimedInteractionMenu = ClaimedInteractionMenu;
        }
    }
    private MerchantConfiguration GetMerchantConfiguration(String id) {
        for (int i=0; i<merchants.size(); i++) {
            MerchantConfiguration MerchantConfiguration = merchants.get(i);
            if (MerchantConfiguration.id.equals(id)) {
                return MerchantConfiguration;
            }
        }
        return null;
    }
    private class WorldMerchantConfiguration {
        public String id;
        public int rarity;
        public boolean enabled;
        public WorldMerchantConfiguration(String id, int rarity, boolean enabled) {
            this.id = id;
            this.rarity = rarity;
            this.enabled = enabled;
        }
    }
    private class WorldConfiguration {
        public String name;
        public int MerchantSpawnFrequency;
        public List<WorldMerchantConfiguration> UsedMerchants;
        public int TotalRarity;
        public WorldConfiguration(String name, int MerchantSpawnFrequency, List<WorldMerchantConfiguration> UsedMerchants, int TotalRarity) {
            this.name = name;
            this.MerchantSpawnFrequency = MerchantSpawnFrequency;
            this.UsedMerchants = UsedMerchants;
            this.TotalRarity = TotalRarity;
        }
        public String MerchantQuery(String MerchantId) {
            for (WorldMerchantConfiguration WorldMerchantConfiguration: UsedMerchants) {
                if (WorldMerchantConfiguration.id.equals(MerchantId)) {
                    if (WorldMerchantConfiguration.enabled) {
                        return "Enabled";
                    }
                    else {
                        return "Disabled";
                    }
                }
            }
            return "Does not exist";
        }
        public String RandomMerchant(Random RandomInstance) {
            int RandomValue = RandomInstance.nextInt(TotalRarity) + 1;
            for (WorldMerchantConfiguration WorldMerchantConfiguration: UsedMerchants) {
                if (WorldMerchantConfiguration.enabled) {
                    RandomValue -= WorldMerchantConfiguration.rarity;
                    if (RandomValue <= 0) {
                        return WorldMerchantConfiguration.id;
                    }
                }
            }
            return null;
        }
    }
    private class InventoryOwner implements InventoryHolder {
        public String owner;
        public InventoryOwner(String owner) {
            this.owner = owner;
        }
        @Override
        public Inventory getInventory() {
            return null;
        }
    }
    private void CreateMerchant(MerchantConfiguration MerchantConfiguration, Location location, Player player, String SpawnedAt) {
        NPC npc = CitizensAPI.getNPCRegistry().createNPC(EntityType.PLAYER, MerchantConfiguration.name);
        MetadataStore NPCData = npc.data();
        NPCData.setPersistent("merchant_id", MerchantConfiguration.id);
        NPCData.setPersistent("merchant_variant", "unclaimed");
        NPCData.setPersistent("merchant_viewers", 0);
        NPCData.setPersistent("creation_time", System.currentTimeMillis());
        npc.getOrAddTrait(Waypoints.class).setWaypointProvider("wander");
        npc.getOrAddTrait(LookClose.class).toggle();
        if (MerchantConfiguration.glow) {
            NPCData.setPersistent(NPC.Metadata.GLOWING, true);
        }
        npc.setProtected(false);
        npc.getOrAddTrait(TargetableTrait.class).setTargetable(true);
        npc.getOrAddTrait(SkinTrait.class).setSkinPersistent(MerchantConfiguration.name, MerchantConfiguration.SkinSignature, MerchantConfiguration.SkinValue);
        npc.spawn(location);
        npc.getNavigator().getDefaultParameters().stuckAction((StuckNPC, navigator) -> {
            MetadataStore StuckNPCData = StuckNPC.data();
            String StuckNPCMerchantVariant = StuckNPCData.get("merchant_variant");
            if (StuckNPCMerchantVariant.endsWith("_moving")) {
                MerchantConfiguration StuckMerchantConfiguration = GetMerchantConfiguration(StuckNPCData.get("merchant_id"));
                Player FollowingPlayer = (Player) StuckNPC.getOrAddTrait(FollowTrait.class).getFollowing();
                Location StuckNPCLocation = StuckNPC.getStoredLocation();
                Location FollowingPlayerLocation = FollowingPlayer.getLocation();
                String StuckNPCWorld = StuckNPCLocation.getWorld().getName();
                String FollowingPlayerWorld = FollowingPlayerLocation.getWorld().getName();
                double distance = -1;
                if (StuckNPCWorld.equals(FollowingPlayerWorld)) {
                    distance = StuckNPCLocation.distance(FollowingPlayerLocation);
                }
        
                int StuckNPCMerchantLostDistance;
                if (StuckNPCMerchantVariant.equals("unclaimed_moving")) {
                    StuckNPCMerchantLostDistance = StuckMerchantConfiguration.UnclaimedLostDistance;
                }
                else {
                    StuckNPCMerchantLostDistance = StuckMerchantConfiguration.ClaimedLostDistance;
                }
        
                if (distance != -1 && distance < StuckNPCMerchantLostDistance) {
                    if (distance > 2) {
                        if (StuckNPCMerchantVariant.equals("unclaimed_moving")) {
                            FollowingPlayer.sendMessage(StuckMerchantConfiguration.UnclaimedStuckDialogue);
                        }
                        else {
                            FollowingPlayer.sendMessage(StuckMerchantConfiguration.ClaimedStuckDialogue);
                        }
                    }
                }
                else {
                    String NewStuckNPCMerchantVariant;
                    if (StuckNPCMerchantVariant.equals("unclaimed_moving")) {
                        NewStuckNPCMerchantVariant = "unclaimed";
                        StuckNPCData.setPersistent("merchant_viewers", 0);
                        StuckNPC.getOrAddTrait(Waypoints.class).setWaypointProvider("wander");
                        FollowingPlayer.sendMessage(StuckMerchantConfiguration.UnclaimedLostDialogue);
                    }
                    else {
                        NewStuckNPCMerchantVariant = "claimed";
                        FollowingPlayer.sendMessage(StuckMerchantConfiguration.ClaimedLostDialogue);
                    }
                    StuckNPC.getOrAddTrait(FollowTrait.class).follow(null);
                    StuckNPCData.setPersistent("merchant_variant", NewStuckNPCMerchantVariant);
        
                    Map<String, String> placeholders = new HashMap<>();
                    placeholders.put("npc_id", Integer.toString(StuckNPC.getId()));
                    placeholders.put("merchant_id", StuckMerchantConfiguration.id);
                    placeholders.put("merchant_name", StuckMerchantConfiguration.name);
                    placeholders.put("merchant_variant", NewStuckNPCMerchantVariant);
                    placeholders.put("merchant_shop", StuckMerchantConfiguration.ClaimedShop);
                    placeholders.put("merchant_x", Integer.toString(StuckNPCLocation.getBlockX()));
                    placeholders.put("merchant_y", Integer.toString(StuckNPCLocation.getBlockY()));
                    placeholders.put("merchant_z", Integer.toString(StuckNPCLocation.getBlockZ()));
                    placeholders.put("merchant_world", StuckNPCWorld);
                    placeholders.put("player", FollowingPlayer.getName());
                    placeholders.put("player_x", Integer.toString(FollowingPlayerLocation.getBlockX()));
                    placeholders.put("player_y", Integer.toString(FollowingPlayerLocation.getBlockY()));
                    placeholders.put("player_z", Integer.toString(FollowingPlayerLocation.getBlockZ()));
                    placeholders.put("player_world", FollowingPlayerWorld);
                    placeholders.put("unfollow_reason", "lost");
        
                    ExecuteEventCommands(FollowStopEventCommands, placeholders);
                    return false;
                }
            }
            return true;
        }).stationaryTicks(60);
        if (MerchantConfiguration.SpawnText != null) {
            player.sendMessage(MerchantConfiguration.SpawnText);
        }
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("npc_id", Integer.toString(npc.getId()));
        placeholders.put("merchant_id", MerchantConfiguration.id);
        placeholders.put("merchant_name", MerchantConfiguration.name);
        placeholders.put("merchant_variant", "unclaimed");
        placeholders.put("merchant_shop", MerchantConfiguration.ClaimedShop);
        placeholders.put("merchant_x", Integer.toString(location.getBlockX()));
        placeholders.put("merchant_y", Integer.toString(location.getBlockY()));
        placeholders.put("merchant_z", Integer.toString(location.getBlockZ()));
        String MerchantWorld = location.getWorld().getName();
        placeholders.put("merchant_world", MerchantWorld);
        placeholders.put("player", player.getName());
        Location PlayerLocation;
        if (SpawnedAt.equals("near_player")) {
            PlayerLocation = player.getLocation();
        } else {
            PlayerLocation = location;
        }
        placeholders.put("player_x", Integer.toString(PlayerLocation.getBlockX()));
        placeholders.put("player_y", Integer.toString(PlayerLocation.getBlockY()));
        placeholders.put("player_z", Integer.toString(PlayerLocation.getBlockZ()));
        placeholders.put("player_world", PlayerLocation.getWorld().getName());
        ExecuteEventCommands(SpawnEventCommands, placeholders);
    }
    @Override
    public void onEnable() {
        saveDefaultConfig();
        FileConfiguration config = getConfig();
        double ConfigVersion = config.getDouble("config_version");
        if (ConfigVersion != 4) {
            getLogger().warning("Found config version mismatch.");
            getLogger().warning("Expected config version: 4");
            getLogger().warning("Current config version: " + ConfigVersion);
            getLogger().warning("Backing up current config file...");
            File ConfigFile = new File(getDataFolder(), "config.yml");
            File BackupConfigFile = new File(getDataFolder(), "old_config.yml");
            boolean FoundSuitableIndex = !BackupConfigFile.exists();
            if (!FoundSuitableIndex) {
                for (int i = 1; i < 101; i++) {
                    BackupConfigFile = new File(getDataFolder(), "old_config_" + i + ".yml");
                    if (!BackupConfigFile.exists()) {
                        FoundSuitableIndex = true;
                        break;
                    }
                }
            }
            if (!FoundSuitableIndex) {
                getLogger().severe("You have too many old config files. Please remove at least one and restart.");
                Bukkit.getPluginManager().disablePlugin(this);
                return;
            }
            getLogger().warning("Current config file saved as " + BackupConfigFile.getName());
            try {
                Files.copy(ConfigFile.toPath(), BackupConfigFile.toPath());
                ConfigFile.delete();
            }
            catch (Exception e) {
                getLogger().severe("Failed to back up current config: " + e.getMessage());
            }
            saveDefaultConfig();
            reloadConfig();
            config = getConfig();
        }
        MerchantDespawnCheckFrequency = config.getInt("merchant_despawn_check_frequency");
        tasks.put("merchant_despawner", Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (NPC npc: CitizensAPI.getNPCRegistry()) {
                MetadataStore NPCData = npc.data();
                String NPCMerchantVariant = NPCData.get("merchant_variant");
                if (NPCMerchantVariant != null && NPCMerchantVariant.startsWith("unclaimed")) {
                    MerchantConfiguration MerchantConfiguration = GetMerchantConfiguration(NPCData.get("merchant_id"));
                    if (System.currentTimeMillis() - (long) NPCData.get("creation_time") >= MerchantConfiguration.DespawnTime * 1000L) {
                        Location NPCLocation = npc.getStoredLocation();
                        npc.destroy();
                        Map<String, String> placeholders = new HashMap<>();
                        placeholders.put("npc_id", Integer.toString(npc.getId()));
                        placeholders.put("merchant_id", MerchantConfiguration.id);
                        placeholders.put("merchant_name", MerchantConfiguration.name);
                        placeholders.put("merchant_variant", NPCMerchantVariant);
                        placeholders.put("merchant_shop", MerchantConfiguration.ClaimedShop);
                        placeholders.put("merchant_x", Integer.toString(NPCLocation.getBlockX()));
                        placeholders.put("merchant_y", Integer.toString(NPCLocation.getBlockY()));
                        placeholders.put("merchant_z", Integer.toString(NPCLocation.getBlockZ()));
                        placeholders.put("merchant_world", NPCLocation.getWorld().getName());
                        ExecuteEventCommands(DespawnEventCommands, placeholders);
                    }
                }
            }
        }, MerchantDespawnCheckFrequency * 20L, MerchantDespawnCheckFrequency * 20L));
        SellGUIPermissionRevokeDelay = config.getLong("sellgui_permission_revoke_delay");
        SuppressMerchantDeathMessage = config.getBoolean("suppress_merchant_death_message");
        MiniMessage MiniMessageInstance = MiniMessage.miniMessage();
        NoPermissionMessage = MiniMessageInstance.deserialize(config.getString("messages.no_permission"));
        String RawItemCraftingNotAllowedMessage = config.getString("messages.item_crafting_not_allowed");
        if (RawItemCraftingNotAllowedMessage != null) {
            ItemCraftingNotAllowedMessage = MiniMessageInstance.deserialize(RawItemCraftingNotAllowedMessage);
        }
        List<String> RawSpawnEventCommands = config.getStringList("events.on_spawn");
        if (!RawSpawnEventCommands.isEmpty()) {
            SpawnEventCommands = RawSpawnEventCommands;
        }
        List<String> RawDespawnEventCommands = config.getStringList("events.on_despawn");
        if (!RawDespawnEventCommands.isEmpty()) {
            DespawnEventCommands = RawDespawnEventCommands;
        }
        List<String> RawDeathEventCommands = config.getStringList("events.on_death");
        if (!RawDeathEventCommands.isEmpty()) {
            DeathEventCommands = RawDeathEventCommands;
        }
        List<String> RawClickEventCommands = config.getStringList("events.on_click");
        if (!RawClickEventCommands.isEmpty()) {
            ClickEventCommands = RawClickEventCommands;
        }
        List<String> RawClaimEventCommands = config.getStringList("events.on_claim");
        if (!RawClaimEventCommands.isEmpty()) {
            ClaimEventCommands = RawClaimEventCommands;
        }
        List<String> RawHealEventCommands = config.getStringList("events.on_heal");
        if (!RawHealEventCommands.isEmpty()) {
            HealEventCommands = RawHealEventCommands;
        }
        List<String> RawItemCraftEventCommands = config.getStringList("events.on_item_craft");
        if (!RawItemCraftEventCommands.isEmpty()) {
            ItemCraftEventCommands = RawItemCraftEventCommands;
        }
        List<String> RawFollowStartEventCommands = config.getStringList("events.on_follow_start");
        if (!RawFollowStartEventCommands.isEmpty()) {
            FollowStartEventCommands = RawFollowStartEventCommands;
        }
        List<String> RawFollowStopEventCommands = config.getStringList("events.on_follow_stop");
        if (!RawFollowStopEventCommands.isEmpty()) {
            FollowStopEventCommands = RawFollowStopEventCommands;
        }
        ConfigurationSection GlobalItemsSection = config.getConfigurationSection("items");
        if (GlobalItemsSection != null) {
            for (String id: GlobalItemsSection.getKeys(false)) {
                ItemIds.add(id);
                ConfigurationSection ItemSection = GlobalItemsSection.getConfigurationSection(id);
                Component name = MiniMessageInstance.deserialize(ItemSection.getString("name"));
                List<Component> lore = new ArrayList<>();
                for (String line: ItemSection.getStringList("lore")) {
                    lore.add(MiniMessageInstance.deserialize(line));
                }
                if (lore.isEmpty()) {
                    lore = null;
                }
                String CustomModelData = ItemSection.getString("custom_model_data");
                ConfigurationSection RecipeSection = ItemSection.getConfigurationSection("recipe");
                List<String> RecipeShape = RecipeSection.getStringList("shape");
                ConfigurationSection RecipeIngredients = RecipeSection.getConfigurationSection("ingredients");
                List<String> worlds = ItemSection.getStringList("worlds");
                items.add(new ItemConfiguration(id, name, lore, CustomModelData, RecipeShape, RecipeIngredients, worlds));
            }
        }
        ConfigurationSection MerchantsSection = config.getConfigurationSection("merchants");
        for (String id: MerchantsSection.getKeys(false)) {
            MerchantIds.add(id);
            ConfigurationSection MerchantSection = MerchantsSection.getConfigurationSection(id);
            String name = MerchantSection.getString("name");
            String SkinValue = MerchantSection.getString("skin_value");
            String SkinSignature = MerchantSection.getString("skin_signature");
            String RawSpawnText = MerchantSection.getString("spawn_text");
            Component SpawnText = null;
            if (RawSpawnText != null) {
                SpawnText = MiniMessageInstance.deserialize(RawSpawnText);
            }
            boolean glow = MerchantSection.getBoolean("glow");
            int SpawnRadius = MerchantSection.getInt("spawn_radius");
            int DespawnTime = MerchantSection.getInt("despawn_time");
            String ClaimType = MerchantSection.getString("claim_type");
            if (!(ClaimType.equals("item") || ClaimType.equals("money"))) {
                getLogger().severe("Merchant " + id + " refers to an unknown claim type: " + ClaimType);
                Bukkit.getPluginManager().disablePlugin(this);
                return;
            }
            List<String> items = MerchantSection.getStringList("items");
            for (String ItemId: items) {
                if (!ItemIds.contains(ItemId)) {
                    getLogger().severe("Merchant " + id + " refers to an unknown item: " + ItemId);
                    Bukkit.getPluginManager().disablePlugin(this);
                    return;
                }
            }
            double ClaimCost = MerchantSection.getDouble("claim_cost");
            ConfigurationSection UnclaimedSection = MerchantSection.getConfigurationSection("unclaimed");
            int UnclaimedLostDistance = UnclaimedSection.getInt("lost_distance");
            Component UnclaimedInteractionDialogue = MiniMessageInstance.deserialize(UnclaimedSection.getString("interaction_dialogue"));
            Component ItemClaimDialogue = MiniMessageInstance.deserialize(UnclaimedSection.getString("item_claim_dialogue"));
            Component IncorrectItemDialogue = MiniMessageInstance.deserialize(UnclaimedSection.getString("incorrect_item_dialogue"));
            Component MoneyClaimDialogue = MiniMessageInstance.deserialize(UnclaimedSection.getString("money_claim_dialogue"));
            Component InsufficientMoneyDialogue = MiniMessageInstance.deserialize(UnclaimedSection.getString("insufficient_money_dialogue"));
            Component UnclaimedFollowDialogue = MiniMessageInstance.deserialize(UnclaimedSection.getString("follow_dialogue"));
            Component UnclaimedUnfollowDialogue = MiniMessageInstance.deserialize(UnclaimedSection.getString("unfollow_dialogue"));
            Component UnclaimedStuckDialogue = MiniMessageInstance.deserialize(UnclaimedSection.getString("stuck_dialogue"));
            Component UnclaimedLostDialogue = MiniMessageInstance.deserialize(UnclaimedSection.getString("lost_dialogue"));
            Component UnclaimedHealDialogue = MiniMessageInstance.deserialize(UnclaimedSection.getString("heal_dialogue"));
            Component UnclaimedIcorrectFoodItemDialogue = MiniMessageInstance.deserialize(UnclaimedSection.getString("incorrect_food_item_dialogue"));
            Component UnclaimedFullHealthDialogue = MiniMessageInstance.deserialize(UnclaimedSection.getString("full_health_dialogue"));
            Component UnclaimedIncorrectFoodItemWhenFullHealthDialogue = MiniMessageInstance.deserialize(UnclaimedSection.getString("incorrect_food_item_when_full_health_dialogue"));
            String UnclaimedShop = UnclaimedSection.getString("shop");
            ConfigurationSection UnclaimedInteractionIconSection = UnclaimedSection.getConfigurationSection("interaction_icon");
            String UnclaimedInteractionIconMaterial = UnclaimedInteractionIconSection.getString("material");
            Component UnclaimedInteractionIconName = MiniMessageInstance.deserialize(UnclaimedInteractionIconSection.getString("name"));
            List<Component> UnclaimedInteractionIconLore = new ArrayList<>();
            for (String line: UnclaimedInteractionIconSection.getStringList("lore")) {
                UnclaimedInteractionIconLore.add(MiniMessageInstance.deserialize(line));
            }
            if (UnclaimedInteractionIconLore.isEmpty()) {
                UnclaimedInteractionIconLore = null;
            }
            String UnclaimedInteractionIconCustomModelData = UnclaimedInteractionIconSection.getString("custom_model_data");
            ConfigurationSection UnclaimedShopIconSection = UnclaimedSection.getConfigurationSection("shop_icon");
            String UnclaimedShopIconMaterial = UnclaimedShopIconSection.getString("material");
            Component UnclaimedShopIconName = MiniMessageInstance.deserialize(UnclaimedShopIconSection.getString("name"));
            List<Component> UnclaimedShopIconLore = new ArrayList<>();
            for (String line: UnclaimedShopIconSection.getStringList("lore")) {
                UnclaimedShopIconLore.add(MiniMessageInstance.deserialize(line));
            }
            if (UnclaimedShopIconLore.isEmpty()) {
                UnclaimedShopIconLore = null;
            }
            String UnclaimedShopIconCustomModelData = UnclaimedShopIconSection.getString("custom_model_data");
            ConfigurationSection UnclaimedSellGUIIconSection = UnclaimedSection.getConfigurationSection("sellgui_icon");
            String UnclaimedSellGUIIconMaterial = UnclaimedSellGUIIconSection.getString("material");
            Component UnclaimedSellGUIIconName = MiniMessageInstance.deserialize(UnclaimedSellGUIIconSection.getString("name"));
            List<Component> UnclaimedSellGUIIconLore = new ArrayList<>();
            for (String line: UnclaimedSellGUIIconSection.getStringList("lore")) {
                UnclaimedSellGUIIconLore.add(MiniMessageInstance.deserialize(line));
            }
            if (UnclaimedSellGUIIconLore.isEmpty()) {
                UnclaimedSellGUIIconLore = null;
            }
            String UnclaimedSellGUIIconCustomModelData = UnclaimedSellGUIIconSection.getString("custom_model_data");
            ConfigurationSection ItemIconSection = UnclaimedSection.getConfigurationSection("item_icon");
            String ItemIconMaterial = ItemIconSection.getString("material");
            Component ItemIconName = MiniMessageInstance.deserialize(ItemIconSection.getString("name"));
            List<Component> ItemIconLore = new ArrayList<>();
            for (String line: ItemIconSection.getStringList("lore")) {
                ItemIconLore.add(MiniMessageInstance.deserialize(line));
            }
            if (ItemIconLore.isEmpty()) {
                ItemIconLore = null;
            }
            String ItemIconCustomModelData = ItemIconSection.getString("custom_model_data");
            ConfigurationSection MoneyIconSection = UnclaimedSection.getConfigurationSection("money_icon");
            String MoneyIconMaterial = MoneyIconSection.getString("material");
            Component MoneyIconName = MiniMessageInstance.deserialize(MoneyIconSection.getString("name"));
            List<Component> MoneyIconLore = new ArrayList<>();
            for (String line: MoneyIconSection.getStringList("lore")) {
                MoneyIconLore.add(MiniMessageInstance.deserialize(line));
            }
            if (MoneyIconLore.isEmpty()) {
                MoneyIconLore = null;
            }
            String MoneyIconCustomModelData = MoneyIconSection.getString("custom_model_data");
            ConfigurationSection UnclaimedFollowIconSection = UnclaimedSection.getConfigurationSection("follow_icon");
            String UnclaimedFollowIconMaterial = UnclaimedFollowIconSection.getString("material");
            Component UnclaimedFollowIconName = MiniMessageInstance.deserialize(UnclaimedFollowIconSection.getString("name"));
            List<Component> UnclaimedFollowIconLore = new ArrayList<>();
            for (String line: UnclaimedFollowIconSection.getStringList("lore")) {
                UnclaimedFollowIconLore.add(MiniMessageInstance.deserialize(line));
            }
            if (UnclaimedFollowIconLore.isEmpty()) {
                UnclaimedFollowIconLore = null;
            }
            String UnclaimedFollowIconCustomModelData = UnclaimedFollowIconSection.getString("custom_model_data");
            ConfigurationSection UnclaimedAlreadyFollowingIconSection = UnclaimedSection.getConfigurationSection("already_following_icon");
            String UnclaimedAlreadyFollowingIconMaterial = UnclaimedAlreadyFollowingIconSection.getString("material");
            Component UnclaimedAlreadyFollowingIconName = MiniMessageInstance.deserialize(UnclaimedAlreadyFollowingIconSection.getString("name"));
            List<Component> UnclaimedAlreadyFollowingIconLore = new ArrayList<>();
            for (String line: UnclaimedAlreadyFollowingIconSection.getStringList("lore")) {
                UnclaimedAlreadyFollowingIconLore.add(MiniMessageInstance.deserialize(line));
            }
            if (UnclaimedAlreadyFollowingIconLore.isEmpty()) {
                UnclaimedAlreadyFollowingIconLore = null;
            }
            String UnclaimedAlreadyFollowingIconCustomModelData = UnclaimedAlreadyFollowingIconSection.getString("custom_model_data");
            ConfigurationSection UnclaimedUnfollowIconSection = UnclaimedSection.getConfigurationSection("unfollow_icon");
            String UnclaimedUnfollowIconMaterial = UnclaimedUnfollowIconSection.getString("material");
            Component UnclaimedUnfollowIconName = MiniMessageInstance.deserialize(UnclaimedUnfollowIconSection.getString("name"));
            List<Component> UnclaimedUnfollowIconLore = new ArrayList<>();
            for (String line: UnclaimedUnfollowIconSection.getStringList("lore")) {
                UnclaimedUnfollowIconLore.add(MiniMessageInstance.deserialize(line));
            }
            if (UnclaimedUnfollowIconLore.isEmpty()) {
                UnclaimedUnfollowIconLore = null;
            }
            String UnclaimedUnfollowIconCustomModelData = UnclaimedUnfollowIconSection.getString("custom_model_data");
            ConfigurationSection UnclaimedInteractionMenuSection = UnclaimedSection.getConfigurationSection("interaction_menu");
            Map<Integer, String> UnclaimedInteractionMenu = new HashMap<>();
            boolean HasClaimAction = false;
            boolean HasUnclaimedShopIcon = false;
            for (String slot: UnclaimedInteractionMenuSection.getKeys(false)) {
                String icon = UnclaimedInteractionMenuSection.getString(slot);
                if (icon.equals("interaction_icon") || icon.equals("shop_icon") || icon.equals("sellgui_icon") || icon.equals("claim_action") || icon.equals("follow_state")) {
                    UnclaimedInteractionMenu.put(Integer.parseInt(slot), icon);
                    if (icon.equals("shop_icon")) {
                        HasUnclaimedShopIcon = true;
                    }
                    else if (icon.equals("claim_action")) {
                        HasClaimAction = true;
                    }
                }
                else {
                    getLogger().severe("Merchant " + id + " refers to an unknown unclaimed interaction menu icon: " + icon);
                    Bukkit.getPluginManager().disablePlugin(this);
                    return;
                }
            }
            if (HasUnclaimedShopIcon && UnclaimedShop == null) {
                getLogger().severe("Merchant " + id + " uses shop_icon in its unclaimed interaction menu but does not define an unclaimed shop");
                Bukkit.getPluginManager().disablePlugin(this);
                return;
            }
            if (!HasClaimAction) {
                getLogger().severe("Merchant " + id + " must have at least one claim_action in its unclaimed interaction menu");
                Bukkit.getPluginManager().disablePlugin(this);
                return;
            }
            ConfigurationSection ClaimedSection = MerchantSection.getConfigurationSection("claimed");
            int ClaimedLostDistance = ClaimedSection.getInt("lost_distance");
            Component ClaimedInteractionDialogue = MiniMessageInstance.deserialize(ClaimedSection.getString("interaction_dialogue"));
            Component ClaimedFollowDialogue = MiniMessageInstance.deserialize(ClaimedSection.getString("follow_dialogue"));
            Component ClaimedUnfollowDialogue = MiniMessageInstance.deserialize(ClaimedSection.getString("unfollow_dialogue"));
            Component ClaimedStuckDialogue = MiniMessageInstance.deserialize(ClaimedSection.getString("stuck_dialogue"));
            Component ClaimedLostDialogue = MiniMessageInstance.deserialize(ClaimedSection.getString("lost_dialogue"));
            Component ClaimedHealDialogue = MiniMessageInstance.deserialize(ClaimedSection.getString("heal_dialogue"));
            Component ClaimedIcorrectFoodItemDialogue = MiniMessageInstance.deserialize(ClaimedSection.getString("incorrect_food_item_dialogue"));
            Component ClaimedFullHealthDialogue = MiniMessageInstance.deserialize(ClaimedSection.getString("full_health_dialogue"));
            Component ClaimedIncorrectFoodItemWhenFullHealthDialogue = MiniMessageInstance.deserialize(ClaimedSection.getString("incorrect_food_item_when_full_health_dialogue"));
            String ClaimedShop = ClaimedSection.getString("shop");
            ConfigurationSection ClaimedInteractionIconSection = ClaimedSection.getConfigurationSection("interaction_icon");
            String ClaimedInteractionIconMaterial = ClaimedInteractionIconSection.getString("material");
            Component ClaimedInteractionIconName = MiniMessageInstance.deserialize(ClaimedInteractionIconSection.getString("name"));
            List<Component> ClaimedInteractionIconLore = new ArrayList<>();
            for (String line: ClaimedInteractionIconSection.getStringList("lore")) {
                ClaimedInteractionIconLore.add(MiniMessageInstance.deserialize(line));
            }
            if (ClaimedInteractionIconLore.isEmpty()) {
                ClaimedInteractionIconLore = null;
            }
            String ClaimedInteractionIconCustomModelData = ClaimedInteractionIconSection.getString("custom_model_data");
            ConfigurationSection ClaimedShopIconSection = ClaimedSection.getConfigurationSection("shop_icon");
            String ClaimedShopIconMaterial = ClaimedShopIconSection.getString("material");
            Component ClaimedShopIconName = MiniMessageInstance.deserialize(ClaimedShopIconSection.getString("name"));
            List<Component> ClaimedShopIconLore = new ArrayList<>();
            for (String line: ClaimedShopIconSection.getStringList("lore")) {
                ClaimedShopIconLore.add(MiniMessageInstance.deserialize(line));
            }
            if (ClaimedShopIconLore.isEmpty()) {
                ClaimedShopIconLore = null;
            }
            String ClaimedShopIconCustomModelData = ClaimedShopIconSection.getString("custom_model_data");
            ConfigurationSection ClaimedSellGUIIconSection = ClaimedSection.getConfigurationSection("sellgui_icon");
            String ClaimedSellGUIIconMaterial = ClaimedSellGUIIconSection.getString("material");
            Component ClaimedSellGUIIconName = MiniMessageInstance.deserialize(ClaimedSellGUIIconSection.getString("name"));
            List<Component> ClaimedSellGUIIconLore = new ArrayList<>();
            for (String line: ClaimedSellGUIIconSection.getStringList("lore")) {
                ClaimedSellGUIIconLore.add(MiniMessageInstance.deserialize(line));
            }
            if (ClaimedSellGUIIconLore.isEmpty()) {
                ClaimedSellGUIIconLore = null;
            }
            String ClaimedSellGUIIconCustomModelData = ClaimedSellGUIIconSection.getString("custom_model_data");
            ConfigurationSection ClaimedFollowIconSection = ClaimedSection.getConfigurationSection("follow_icon");
            String ClaimedFollowIconMaterial = ClaimedFollowIconSection.getString("material");
            Component ClaimedFollowIconName = MiniMessageInstance.deserialize(ClaimedFollowIconSection.getString("name"));
            List<Component> ClaimedFollowIconLore = new ArrayList<>();
            for (String line: ClaimedFollowIconSection.getStringList("lore")) {
                ClaimedFollowIconLore.add(MiniMessageInstance.deserialize(line));
            }
            if (ClaimedFollowIconLore.isEmpty()) {
                ClaimedFollowIconLore = null;
            }
            String ClaimedFollowIconCustomModelData = ClaimedFollowIconSection.getString("custom_model_data");
            ConfigurationSection ClaimedAlreadyFollowingIconSection = ClaimedSection.getConfigurationSection("already_following_icon");
            String ClaimedAlreadyFollowingIconMaterial = ClaimedAlreadyFollowingIconSection.getString("material");
            Component ClaimedAlreadyFollowingIconName = MiniMessageInstance.deserialize(ClaimedAlreadyFollowingIconSection.getString("name"));
            List<Component> ClaimedAlreadyFollowingIconLore = new ArrayList<>();
            for (String line: ClaimedAlreadyFollowingIconSection.getStringList("lore")) {
                ClaimedAlreadyFollowingIconLore.add(MiniMessageInstance.deserialize(line));
            }
            if (ClaimedAlreadyFollowingIconLore.isEmpty()) {
                ClaimedAlreadyFollowingIconLore = null;
            }
            String ClaimedAlreadyFollowingIconCustomModelData = ClaimedAlreadyFollowingIconSection.getString("custom_model_data");
            ConfigurationSection ClaimedUnfollowIconSection = ClaimedSection.getConfigurationSection("unfollow_icon");
            String ClaimedUnfollowIconMaterial = ClaimedUnfollowIconSection.getString("material");
            Component ClaimedUnfollowIconName = MiniMessageInstance.deserialize(ClaimedUnfollowIconSection.getString("name"));
            List<Component> ClaimedUnfollowIconLore = new ArrayList<>();
            for (String line: ClaimedUnfollowIconSection.getStringList("lore")) {
                ClaimedUnfollowIconLore.add(MiniMessageInstance.deserialize(line));
            }
            if (ClaimedUnfollowIconLore.isEmpty()) {
                ClaimedUnfollowIconLore = null;
            }
            String ClaimedUnfollowIconCustomModelData = ClaimedUnfollowIconSection.getString("custom_model_data");
            ConfigurationSection ClaimedInteractionMenuSection = ClaimedSection.getConfigurationSection("interaction_menu");
            Map<Integer, String> ClaimedInteractionMenu = new HashMap<>();
            boolean HasClaimedShopIcon = false;
            for (String slot: ClaimedInteractionMenuSection.getKeys(false)) {
                String icon = ClaimedInteractionMenuSection.getString(slot);
                if (icon.equals("interaction_icon") || icon.equals("shop_icon") || icon.equals("sellgui_icon") || icon.equals("follow_state")) {
                    ClaimedInteractionMenu.put(Integer.parseInt(slot), icon);
                    if (icon.equals("shop_icon")) {
                        HasClaimedShopIcon = true;
                    }
                }
                else {
                    getLogger().severe("Merchant " + id + " refers to an unknown claimed interaction menu icon: " + icon);
                    Bukkit.getPluginManager().disablePlugin(this);
                    return;
                }
            }
            if (!HasClaimedShopIcon) {
                getLogger().severe("Merchant " + id + " must have at least one shop_icon in its claimed interaction menu");
                Bukkit.getPluginManager().disablePlugin(this);
                return;
            }
            merchants.add(new MerchantConfiguration(
                    id, name, SkinValue, SkinSignature, SpawnText, glow, SpawnRadius, DespawnTime, ClaimType, items, ClaimCost,
                    UnclaimedLostDistance,
                    UnclaimedInteractionDialogue, ItemClaimDialogue, IncorrectItemDialogue, MoneyClaimDialogue, InsufficientMoneyDialogue, UnclaimedFollowDialogue, UnclaimedUnfollowDialogue, UnclaimedStuckDialogue, UnclaimedLostDialogue, UnclaimedHealDialogue, UnclaimedIcorrectFoodItemDialogue, UnclaimedFullHealthDialogue, UnclaimedIncorrectFoodItemWhenFullHealthDialogue,
                    UnclaimedShop,
                    UnclaimedInteractionIconMaterial, UnclaimedInteractionIconName, UnclaimedInteractionIconLore, UnclaimedInteractionIconCustomModelData,
                    UnclaimedShopIconMaterial, UnclaimedShopIconName, UnclaimedShopIconLore, UnclaimedShopIconCustomModelData,
                    UnclaimedSellGUIIconMaterial, UnclaimedSellGUIIconName, UnclaimedSellGUIIconLore, UnclaimedSellGUIIconCustomModelData,
                    ItemIconMaterial, ItemIconName, ItemIconLore, ItemIconCustomModelData,
                    MoneyIconMaterial, MoneyIconName, MoneyIconLore, MoneyIconCustomModelData,
                    UnclaimedFollowIconMaterial, UnclaimedFollowIconName, UnclaimedFollowIconLore, UnclaimedFollowIconCustomModelData,
                    UnclaimedAlreadyFollowingIconMaterial, UnclaimedAlreadyFollowingIconName, UnclaimedAlreadyFollowingIconLore, UnclaimedAlreadyFollowingIconCustomModelData,
                    UnclaimedUnfollowIconMaterial, UnclaimedUnfollowIconName, UnclaimedUnfollowIconLore, UnclaimedUnfollowIconCustomModelData,
                    UnclaimedInteractionMenu,
                    ClaimedLostDistance,
                    ClaimedInteractionDialogue, ClaimedFollowDialogue, ClaimedUnfollowDialogue, ClaimedStuckDialogue, ClaimedLostDialogue, ClaimedHealDialogue, ClaimedIcorrectFoodItemDialogue, ClaimedFullHealthDialogue, ClaimedIncorrectFoodItemWhenFullHealthDialogue,
                    ClaimedShop,
                    ClaimedInteractionIconMaterial, ClaimedInteractionIconName, ClaimedInteractionIconLore, ClaimedInteractionIconCustomModelData,
                    ClaimedShopIconMaterial, ClaimedShopIconName, ClaimedShopIconLore, ClaimedShopIconCustomModelData,
                    ClaimedSellGUIIconMaterial, ClaimedSellGUIIconName, ClaimedSellGUIIconLore, ClaimedSellGUIIconCustomModelData,
                    ClaimedFollowIconMaterial, ClaimedFollowIconName, ClaimedFollowIconLore, ClaimedFollowIconCustomModelData,
                    ClaimedAlreadyFollowingIconMaterial, ClaimedAlreadyFollowingIconName, ClaimedAlreadyFollowingIconLore, ClaimedAlreadyFollowingIconCustomModelData,
                    ClaimedUnfollowIconMaterial, ClaimedUnfollowIconName, ClaimedUnfollowIconLore, ClaimedUnfollowIconCustomModelData,
                    ClaimedInteractionMenu
            ));
        }
        if (merchants.isEmpty()) {
            getLogger().severe("You must have atleast one merchant defined");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        ConfigurationSection WorldsSection = config.getConfigurationSection("worlds");
        if (WorldsSection != null) {
            for (String WorldName: WorldsSection.getKeys(false)) {
                World world = Bukkit.getWorld(WorldName);
                if (world == null) {
                    getLogger().severe("World " + WorldName + " does not exist");
                    Bukkit.getPluginManager().disablePlugin(this);
                    return;
                }
                WorldNames.add(WorldName);
                ConfigurationSection WorldSection = WorldsSection.getConfigurationSection(WorldName);
                ConfigurationSection WorldMerchantsSection = WorldSection.getConfigurationSection("merchants");
                List<WorldMerchantConfiguration> UsedMerchants = new ArrayList<>();
                int TotalRarity = 0;
                boolean HasEnabledMerchants = false;
                for (String MerchantId: WorldMerchantsSection.getKeys(false)) {
                    if (GetMerchantConfiguration(MerchantId) == null) {
                        getLogger().severe("World " + WorldName + " refers to an unknown merchant: " + MerchantId);
                        Bukkit.getPluginManager().disablePlugin(this);
                        return;
                    }
                    ConfigurationSection MerchantSection = WorldMerchantsSection.getConfigurationSection(MerchantId);
                    boolean enabled = MerchantSection.getBoolean("enabled");
                    int rarity = MerchantSection.getInt("rarity");
                    if (enabled) {
                        if (rarity > -1) {
                            TotalRarity += rarity;
                            HasEnabledMerchants = true;
                        }
                        else {
                            getLogger().severe("The rarity for merchant " + MerchantId + " in world " + WorldName + " should be greater than or equal to 0");
                            Bukkit.getPluginManager().disablePlugin(this);
                            return;
                        }
                    }
                    UsedMerchants.add(new WorldMerchantConfiguration(MerchantId, rarity, enabled));
                }
                if (UsedMerchants.isEmpty()) {
                    getLogger().severe("World " + WorldName + " must have atleast one merchant listed");
                    Bukkit.getPluginManager().disablePlugin(this);
                    return;
                }
                WorldConfiguration WorldConfiguration = new WorldConfiguration(WorldName, WorldSection.getInt("merchant_spawn_frequency"), UsedMerchants, TotalRarity);
                if (HasEnabledMerchants) {
                    if (TotalRarity != 0) {
                        long MerchantSpawnFrequency = WorldConfiguration.MerchantSpawnFrequency * 20L;
                        tasks.put(WorldConfiguration.name + "_merchant_spawner", Bukkit.getScheduler().runTaskTimer(this, () -> {
                            List<Player> WorldPlayers = world.getPlayers();
                            if (!WorldPlayers.isEmpty()) {
                                Player RandomPlayer = WorldPlayers.get(RandomInstance.nextInt(WorldPlayers.size()));
                                MerchantConfiguration MerchantData = GetMerchantConfiguration(WorldConfiguration.RandomMerchant(RandomInstance));
                                int NewX = RandomPlayer.getLocation().blockX() + RandomInstance.nextInt(MerchantData.SpawnRadius * 2 + 1) - MerchantData.SpawnRadius;
                                int NewZ = RandomPlayer.getLocation().blockZ() + RandomInstance.nextInt(MerchantData.SpawnRadius * 2 + 1) - MerchantData.SpawnRadius;
                                CreateMerchant(MerchantData, new Location(world, NewX + 0.5, world.getHighestBlockYAt(NewX, NewZ) + 1, NewZ + 0.5), RandomPlayer, "near_player");
                            }
                        }, MerchantSpawnFrequency, MerchantSpawnFrequency));
                    }
                    else {
                        getLogger().severe("Total rarity of enabled merchants for world " + WorldName + " cannot be 0");
                        Bukkit.getPluginManager().disablePlugin(this);
                        return;
                    }
                }
                worlds.add(WorldConfiguration);
            }
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        new Metrics(this, 34647);
        String VersionString = "";
        int VersionInteger = 0;
        HttpURLConnection GithubRequest = null;
        Scanner scanner = null;
        try {
            GithubRequest = (HttpURLConnection) new URI("https://api.github.com/repos/MahinBro001238/WanderingMerchants/releases/latest").toURL().openConnection();
            GithubRequest.setConnectTimeout(5000);
            GithubRequest.setReadTimeout(5000);
            scanner = new Scanner(GithubRequest.getInputStream());
            VersionString = scanner.useDelimiter("\\A").next().split("\"tag_name\":\"v")[1].split("\"")[0];
            scanner.close();
            GithubRequest.disconnect();
            VersionInteger = Integer.parseInt(VersionString.replace(".", ""));
        }
        catch (Exception e) {
            if (GithubRequest != null) {
                GithubRequest.disconnect();
            }
            if (scanner != null) {
                scanner.close();
            }
        }
        if (VersionInteger > 122) {
            UpdateStatus = "There is a new version available: v" + VersionString;
        }
        else if (VersionInteger == 122) {
            UpdateStatus = "You are using the latest version";
        }
        else {
            UpdateStatus = "Unable to check for updates";
        }
    }
    @EventHandler
    public void OnCitizensEnable(CitizensEnableEvent event) {
        for (NPC npc: CitizensAPI.getNPCRegistry()) {
            MetadataStore NPCData = npc.data();
            String NPCMerchantId = NPCData.get("merchant_id");
            if (NPCMerchantId != null) {
                MerchantConfiguration MerchantConfiguration = GetMerchantConfiguration(NPCMerchantId);
                if (MerchantConfiguration != null) {
                    String WorldName = npc.getStoredLocation().getWorld().getName();
                    boolean WorldFound = false;
                    for (WorldConfiguration WorldConfiguration: worlds) {
                        if (WorldConfiguration.name.equals(WorldName)) {
                            WorldFound = true;
                            String MerchantStatus = WorldConfiguration.MerchantQuery(NPCMerchantId);
                            if (MerchantStatus.equals("Enabled")) {
                                String NPCMerchantVariant = NPCData.get("merchant_variant");
                                // ------------------------------
                                // Legacy Code
                                // ------------------------------
                                NPCMerchantVariant = NPCMerchantVariant.replace("stray", "unclaimed").replace("shopkeeper", "claimed");
                                NPCData.setPersistent("merchant_variant", NPCMerchantVariant);
                                // ------------------------------
                                if (NPCMerchantVariant.equals("unclaimed")) {
                                    NPCData.setPersistent("merchant_viewers", 0);
                                    npc.getOrAddTrait(Waypoints.class).setWaypointProvider("wander");
                                }
                                else if (NPCMerchantVariant.endsWith("_moving")) {
                                    String NewNPCMerchantVariant;
                                    if (NPCMerchantVariant.equals("unclaimed_moving")) {
                                        NewNPCMerchantVariant = "unclaimed";
                                        NPCData.setPersistent("merchant_viewers", 0);
                                        npc.getOrAddTrait(Waypoints.class).setWaypointProvider("wander");
                                    }
                                    else {
                                        NewNPCMerchantVariant = "claimed";
                                    }
                                    npc.getOrAddTrait(FollowTrait.class).follow(null);
                                    NPCData.setPersistent("merchant_variant", NewNPCMerchantVariant);
                                }
                                npc.setName(MerchantConfiguration.name);
                                npc.getOrAddTrait(SkinTrait.class).setSkinPersistent(MerchantConfiguration.name, MerchantConfiguration.SkinSignature, MerchantConfiguration.SkinValue);
                                npc.spawn(npc.getStoredLocation());
                                npc.getNavigator().getDefaultParameters().stuckAction((StuckNPC, navigator) -> {
                                    MetadataStore StuckNPCData = StuckNPC.data();
                                    String StuckNPCMerchantVariant = StuckNPCData.get("merchant_variant");
                                    if (StuckNPCMerchantVariant.endsWith("_moving")) {
                                        MerchantConfiguration StuckMerchantConfiguration = GetMerchantConfiguration(StuckNPCData.get("merchant_id"));
                                        Player FollowingPlayer = (Player) StuckNPC.getOrAddTrait(FollowTrait.class).getFollowing();
                                        Location StuckNPCLocation = StuckNPC.getStoredLocation();
                                        Location FollowingPlayerLocation = FollowingPlayer.getLocation();
                                        String StuckNPCWorld = StuckNPCLocation.getWorld().getName();
                                        String FollowingPlayerWorld = FollowingPlayerLocation.getWorld().getName();
                                        double distance = -1;
                                        if (StuckNPCWorld.equals(FollowingPlayerWorld)) {
                                            distance = StuckNPCLocation.distance(FollowingPlayerLocation);
                                        }
                                
                                        int StuckNPCMerchantLostDistance;
                                        if (StuckNPCMerchantVariant.equals("unclaimed_moving")) {
                                            StuckNPCMerchantLostDistance = StuckMerchantConfiguration.UnclaimedLostDistance;
                                        }
                                        else {
                                            StuckNPCMerchantLostDistance = StuckMerchantConfiguration.ClaimedLostDistance;
                                        }
                                
                                        if (distance != -1 && distance < StuckNPCMerchantLostDistance) {
                                            if (distance > 2) {
                                                if (StuckNPCMerchantVariant.equals("unclaimed_moving")) {
                                                    FollowingPlayer.sendMessage(StuckMerchantConfiguration.UnclaimedStuckDialogue);
                                                }
                                                else {
                                                    FollowingPlayer.sendMessage(StuckMerchantConfiguration.ClaimedStuckDialogue);
                                                }
                                            }
                                        }
                                        else {
                                            String NewStuckNPCMerchantVariant;
                                            if (StuckNPCMerchantVariant.equals("unclaimed_moving")) {
                                                NewStuckNPCMerchantVariant = "unclaimed";
                                                StuckNPCData.setPersistent("merchant_viewers", 0);
                                                StuckNPC.getOrAddTrait(Waypoints.class).setWaypointProvider("wander");
                                                FollowingPlayer.sendMessage(StuckMerchantConfiguration.UnclaimedLostDialogue);
                                            }
                                            else {
                                                NewStuckNPCMerchantVariant = "claimed";
                                                FollowingPlayer.sendMessage(StuckMerchantConfiguration.ClaimedLostDialogue);
                                            }
                                            StuckNPC.getOrAddTrait(FollowTrait.class).follow(null);
                                            StuckNPCData.setPersistent("merchant_variant", NewStuckNPCMerchantVariant);
                                
                                            Map<String, String> placeholders = new HashMap<>();
                                            placeholders.put("npc_id", Integer.toString(StuckNPC.getId()));
                                            placeholders.put("merchant_id", StuckMerchantConfiguration.id);
                                            placeholders.put("merchant_name", StuckMerchantConfiguration.name);
                                            placeholders.put("merchant_variant", NewStuckNPCMerchantVariant);
                                            placeholders.put("merchant_shop", StuckMerchantConfiguration.ClaimedShop);
                                            placeholders.put("merchant_x", Integer.toString(StuckNPCLocation.getBlockX()));
                                            placeholders.put("merchant_y", Integer.toString(StuckNPCLocation.getBlockY()));
                                            placeholders.put("merchant_z", Integer.toString(StuckNPCLocation.getBlockZ()));
                                            placeholders.put("merchant_world", StuckNPCWorld);
                                            placeholders.put("player", FollowingPlayer.getName());
                                            placeholders.put("player_x", Integer.toString(FollowingPlayerLocation.getBlockX()));
                                            placeholders.put("player_y", Integer.toString(FollowingPlayerLocation.getBlockY()));
                                            placeholders.put("player_z", Integer.toString(FollowingPlayerLocation.getBlockZ()));
                                            placeholders.put("player_world", FollowingPlayerWorld);
                                            placeholders.put("unfollow_reason", "lost");
                                
                                            ExecuteEventCommands(FollowStopEventCommands, placeholders);
                                            return false;
                                        }
                                    }
                                    return true;
                                }).stationaryTicks(60);
                            }
                            else if (MerchantStatus.equals("Disabled")) {
                                npc.despawn();
                            }
                            else {
                                npc.destroy();
                            }
                            break;
                        }
                    }
                    if (!WorldFound) {
                        npc.destroy();
                    }
                }
                else {
                    npc.destroy();
                }
            }
        }
        getLogger().info("=============================================");
        getLogger().info("Wandering Merchants v1.2.2");
        getLogger().info("Made by MahinBro001238");
        getLogger().info("Licensed under the Apache License 2.0");
        getLogger().info("For support: https://discord.gg/8yrbGUCFFD");
        getLogger().info(UpdateStatus);
        getLogger().info("Wandering Merchants has been enabled");
        getLogger().info("=============================================");
    }
    @EventHandler
    public void OnItemCraft(CraftItemEvent event) {
        ItemStack result = event.getRecipe().getResult();
        ItemMeta ItemMeta = result.getItemMeta();
        if (ItemMeta != null && ItemMeta.getPersistentDataContainer().has(MerchantItemKey)) {
            Player player = (Player) event.getWhoClicked();
            String WorldName = player.getWorld().getName();
            String ItemId = ItemMeta.getPersistentDataContainer().get(MerchantItemKey, PersistentDataType.STRING);
            if (!GetItemConfiguration(ItemId).worlds.contains(WorldName)) {
                event.setCancelled(true);
                if (ItemCraftingNotAllowedMessage != null) {
                    player.sendMessage(ItemCraftingNotAllowedMessage);
                }
            }
            else {
                Map<String, String> placeholders = new HashMap<>();
                placeholders.put("item_id", ItemId);
                String PlayerName = player.getName();
                placeholders.put("player", PlayerName);
                Location PlayerLocation = player.getLocation();
                placeholders.put("player_x", Integer.toString(PlayerLocation.getBlockX()));
                placeholders.put("player_y", Integer.toString(PlayerLocation.getBlockY()));
                placeholders.put("player_z", Integer.toString(PlayerLocation.getBlockZ()));
                placeholders.put("player_world", PlayerLocation.getWorld().getName());
                ExecuteEventCommands(ItemCraftEventCommands, placeholders);
            }
        }
    }
    @EventHandler
    public void OnNPCRightClick(NPCRightClickEvent event) {
        NPC npc = event.getNPC();
        MetadataStore NPCData = npc.data();
        String NPCMerchantId = NPCData.get("merchant_id");
        if (NPCMerchantId != null) {
            if (npc.isSpawned()) {
                String NPCMerchantVariant = NPCData.get("merchant_variant");
                String NPCName = npc.getName();
                Player player = event.getClicker();
                String PlayerName = player.getName();
                MerchantConfiguration MerchantConfiguration = GetMerchantConfiguration(NPCMerchantId);
                int NPCId = npc.getId();
                Inventory GUI = Bukkit.createInventory(new InventoryOwner("Wandering Merchants " + NPCId + " " + NPCMerchantVariant + " Interaction Menu GUI"), 45, Component.text(NPCName));
                if (NPCMerchantVariant.equals("unclaimed")) {
                    npc.getOrAddTrait(Waypoints.class).setWaypointProvider("linear");
                    NPCData.setPersistent(NPC.Metadata.GLOWING, false);
                    NPCData.setPersistent("merchant_viewers", (int) NPCData.get("merchant_viewers") + 1);
                    for (Map.Entry<Integer, String> IconEntry : MerchantConfiguration.UnclaimedInteractionMenu.entrySet()) {
                        int slot = IconEntry.getKey();
                        String icon = IconEntry.getValue();
                        if (icon.equals("interaction_icon")) {
                            GUI.setItem(slot, MerchantConfiguration.UnclaimedInteractionIcon);
                        }
                        else if (icon.equals("shop_icon")) {
                            GUI.setItem(slot, MerchantConfiguration.UnclaimedShopIcon);
                        }
                        else if (icon.equals("sellgui_icon")) {
                            GUI.setItem(slot, MerchantConfiguration.UnclaimedSellGUIIcon);
                        }
                        else if (icon.equals("claim_action")) {
                            if (MerchantConfiguration.ClaimType.equals("item")) {
                                GUI.setItem(slot, MerchantConfiguration.ItemIcon);
                            }
                            else {
                                GUI.setItem(slot, MerchantConfiguration.MoneyIcon);
                            }
                        }
                        else if (icon.equals("follow_state")) {
                            GUI.setItem(slot, MerchantConfiguration.UnclaimedFollowIcon);
                        }
                    }
                }
                else if (NPCMerchantVariant.equals("unclaimed_moving")) {
                    for (Map.Entry<Integer, String> IconEntry : MerchantConfiguration.UnclaimedInteractionMenu.entrySet()) {
                        int slot = IconEntry.getKey();
                        String icon = IconEntry.getValue();
                        if (icon.equals("interaction_icon")) {
                            GUI.setItem(slot, MerchantConfiguration.UnclaimedInteractionIcon);
                        }
                        else if (icon.equals("shop_icon")) {
                            GUI.setItem(slot, MerchantConfiguration.UnclaimedShopIcon);
                        }
                        else if (icon.equals("sellgui_icon")) {
                            GUI.setItem(slot, MerchantConfiguration.UnclaimedSellGUIIcon);
                        }
                        else if (icon.equals("claim_action")) {
                            if (MerchantConfiguration.ClaimType.equals("item")) {
                                GUI.setItem(slot, MerchantConfiguration.ItemIcon);
                            }
                            else {
                                GUI.setItem(slot, MerchantConfiguration.MoneyIcon);
                            }
                        }
                        else if (icon.equals("follow_state")) {
                            String FollowingName = npc.getOrAddTrait(FollowTrait.class).getFollowing().getName();
                            if (PlayerName.equals(FollowingName)) {
                                GUI.setItem(slot, MerchantConfiguration.UnclaimedUnfollowIcon);
                            }
                            else {
                                GUI.setItem(slot, MerchantConfiguration.UnclaimedAlreadyFollowingIcon);
                            }
                        }
                    }
                }
                else if (NPCMerchantVariant.equals("claimed")) {
                    for (Map.Entry<Integer, String> IconEntry : MerchantConfiguration.ClaimedInteractionMenu.entrySet()) {
                        int slot = IconEntry.getKey();
                        String icon = IconEntry.getValue();
                        if (icon.equals("interaction_icon")) {
                            GUI.setItem(slot, MerchantConfiguration.ClaimedInteractionIcon);
                        }
                        else if (icon.equals("shop_icon")) {
                            GUI.setItem(slot, MerchantConfiguration.ClaimedShopIcon);
                        }
                        else if (icon.equals("sellgui_icon")) {
                            GUI.setItem(slot, MerchantConfiguration.ClaimedSellGUIIcon);
                        }
                        else if (icon.equals("follow_state")) {
                            GUI.setItem(slot, MerchantConfiguration.ClaimedFollowIcon);
                        }
                    }
                }
                else {
                    for (Map.Entry<Integer, String> IconEntry : MerchantConfiguration.ClaimedInteractionMenu.entrySet()) {
                        int slot = IconEntry.getKey();
                        String icon = IconEntry.getValue();
                        if (icon.equals("interaction_icon")) {
                            GUI.setItem(slot, MerchantConfiguration.ClaimedInteractionIcon);
                        }
                        else if (icon.equals("shop_icon")) {
                            GUI.setItem(slot, MerchantConfiguration.ClaimedShopIcon);
                        }
                        else if (icon.equals("sellgui_icon")) {
                            GUI.setItem(slot, MerchantConfiguration.ClaimedSellGUIIcon);
                        }
                        else if (icon.equals("follow_state")) {
                            String FollowingName = npc.getOrAddTrait(FollowTrait.class).getFollowing().getName();
                            if (PlayerName.equals(FollowingName)) {
                                GUI.setItem(slot, MerchantConfiguration.ClaimedUnfollowIcon);
                            }
                            else {
                                GUI.setItem(slot, MerchantConfiguration.ClaimedAlreadyFollowingIcon);
                            }
                        }
                    }
                }
                GUI.setItem(36, CreateItem(Material.REDSTONE_BLOCK, Component.text("Health: " + String.format("%.1f", ((LivingEntity) npc.getEntity()).getHealth()) + "/20.0"), null, null, InteractionMenuItemKey, "health_icon"));
                player.openInventory(GUI);
                Map<String, String> placeholders = new HashMap<>();
                placeholders.put("npc_id", Integer.toString(NPCId));
                placeholders.put("merchant_id", NPCMerchantId);
                placeholders.put("merchant_name", MerchantConfiguration.name);
                placeholders.put("merchant_variant", NPCMerchantVariant);
                placeholders.put("merchant_shop", MerchantConfiguration.ClaimedShop);
                Location NPCLocation = npc.getStoredLocation();
                placeholders.put("merchant_x", Integer.toString(NPCLocation.getBlockX()));
                placeholders.put("merchant_y", Integer.toString(NPCLocation.getBlockY()));
                placeholders.put("merchant_z", Integer.toString(NPCLocation.getBlockZ()));
                String MerchantWorld = NPCLocation.getWorld().getName();
                placeholders.put("merchant_world", MerchantWorld);
                placeholders.put("player", PlayerName);
                Location PlayerLocation = player.getLocation();
                placeholders.put("player_x", Integer.toString(PlayerLocation.getBlockX()));
                placeholders.put("player_y", Integer.toString(PlayerLocation.getBlockY()));
                placeholders.put("player_z", Integer.toString(PlayerLocation.getBlockZ()));
                placeholders.put("player_world", PlayerLocation.getWorld().getName());
                ExecuteEventCommands(ClickEventCommands, placeholders);
            }
        }
    }
    @EventHandler
    public void OnInventoryClick(InventoryClickEvent event) {
        Inventory inventory = event.getInventory();
        InventoryHolder owner = inventory.getHolder();
        if (owner instanceof InventoryOwner) {
            event.setCancelled(true);
            String OwnerString = ((InventoryOwner) owner).owner;
            if (!OwnerString.equals("Wandering Merchants Item Crafting GUI") && !OwnerString.endsWith("Test Interaction Menu GUI")) {
                String[] OwnerStringParts = OwnerString.split(" ");
                int NPCId = Integer.parseInt(OwnerStringParts[2]);
                NPC npc = CitizensAPI.getNPCRegistry().getById(NPCId);
                if (npc != null) {
                    MetadataStore NPCData = npc.data();
                    String NPCMerchantId = NPCData.get("merchant_id");
                    String NPCMerchantVariant = NPCData.get("merchant_variant");
                    if (OwnerStringParts[3].equals(NPCMerchantVariant)) {
                        ItemStack ClickedItem = event.getCurrentItem();
                        if (ClickedItem != null) {
                            String ClickedItemInteractionMenuKey = ClickedItem.getItemMeta().getPersistentDataContainer().get(InteractionMenuItemKey, PersistentDataType.STRING);
                            if (ClickedItemInteractionMenuKey != null) {
                                Player player = (Player) event.getWhoClicked();
                                MerchantConfiguration MerchantConfiguration = GetMerchantConfiguration(NPCMerchantId);
                                if (ClickedItemInteractionMenuKey.equals("interaction_icon")) {
                                    if (NPCMerchantVariant.startsWith("unclaimed")) {
                                        player.sendMessage(MerchantConfiguration.UnclaimedInteractionDialogue);
                                    }
                                    else {
                                        player.sendMessage(MerchantConfiguration.ClaimedInteractionDialogue);
                                    }
                                    player.closeInventory();
                                }
                                else if (ClickedItemInteractionMenuKey.equals("shop_icon")) {
                                    String MerchantShop;
                                    if (NPCMerchantVariant.startsWith("unclaimed")) {
                                        MerchantShop = MerchantConfiguration.UnclaimedShop;
                                        if (NPCMerchantVariant.equals("unclaimed")) {
                                            player.setMetadata("viewing_merchant", new FixedMetadataValue(this, NPCId));
                                        }
                                    }
                                    else {
                                        MerchantShop = MerchantConfiguration.ClaimedShop;
                                    }
                                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "shop " + MerchantShop + " " + player.getName());
                                }
                                else if (ClickedItemInteractionMenuKey.equals("sellgui_icon")) {
                                    String MerchantShop;
                                    if (NPCMerchantVariant.startsWith("unclaimed")) {
                                        MerchantShop = MerchantConfiguration.UnclaimedShop;
                                        if (NPCMerchantVariant.equals("unclaimed")) {
                                            player.setMetadata("viewing_merchant", new FixedMetadataValue(this, NPCId));
                                        }
                                    }
                                    else {
                                        MerchantShop = MerchantConfiguration.ClaimedShop;
                                    }
                                    PermissionAttachment permission = player.addAttachment(this);
                                    permission.setPermission("economyshopgui.sellgui." + MerchantShop, true);
                                    player.setMetadata("sellgui_permission_container", new FixedMetadataValue(this, permission));
                                    player.recalculatePermissions();
                                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "sellgui " + player.getName());
                                }
                                else if (ClickedItemInteractionMenuKey.equals("item_icon")) {
                                    if (event.getClick() == ClickType.RIGHT) {
                                        ItemConfiguration ItemConfiguration = GetItemConfiguration(MerchantConfiguration.items.get(0));
                                        inventory.setContents(ItemConfiguration.ItemCraftingRecipeGUI.getContents().clone());
                                        inventory.setItem(0, ItemConfiguration.item);
                                        inventory.setItem(36, CreateItem(Material.REDSTONE_BLOCK, Component.text("Health: " + String.format("%.1f", ((LivingEntity) npc.getEntity()).getHealth()) + "/20.0"), null, null, InteractionMenuItemKey, "health_icon"));
                                        if (MerchantConfiguration.items.size() > 1) {
                                            inventory.setItem(41, CreateItem(Material.LIME_CONCRETE, Component.text("Go to page 2"), null, null, InteractionMenuItemKey, "next_page"));
                                        }
                                    }
                                    else if (event.getClick() == ClickType.LEFT) {
                                        ItemStack ItemInHand = player.getInventory().getItemInMainHand();
                                        ItemMeta ItemInHandItemMeta = ItemInHand.getItemMeta();
                                        String ItemId = null;
                                        if (ItemInHandItemMeta != null) {
                                            ItemId = ItemInHandItemMeta.getPersistentDataContainer().get(MerchantItemKey, PersistentDataType.STRING);
                                        }
                                        if (ItemId != null && MerchantConfiguration.items.contains(ItemId)) {
                                            ItemInHand.setAmount(ItemInHand.getAmount() - 1);
                                            String NewNPCMerchantVariant;
                                            if (NPCMerchantVariant.equals("unclaimed")) {
                                                NPCData.remove("merchant_viewers");
                                                NewNPCMerchantVariant = "claimed";
                                            }
                                            else {
                                                NewNPCMerchantVariant = "claimed_moving";
                                            }
                                            NPCData.setPersistent("merchant_variant", NewNPCMerchantVariant);
                                            player.sendMessage(MerchantConfiguration.ItemClaimDialogue);
                                            Map<String, String> placeholders = new HashMap<>();
                                            placeholders.put("npc_id", Integer.toString(NPCId));
                                            placeholders.put("merchant_id", NPCMerchantId);
                                            placeholders.put("merchant_name", MerchantConfiguration.name);
                                            placeholders.put("merchant_variant", NewNPCMerchantVariant);
                                            placeholders.put("merchant_shop", MerchantConfiguration.ClaimedShop);
                                            Location NPCLocation = npc.getStoredLocation();
                                            placeholders.put("merchant_x", Integer.toString(NPCLocation.getBlockX()));
                                            placeholders.put("merchant_y", Integer.toString(NPCLocation.getBlockY()));
                                            placeholders.put("merchant_z", Integer.toString(NPCLocation.getBlockZ()));
                                            placeholders.put("merchant_world", NPCLocation.getWorld().getName());
                                            placeholders.put("player", player.getName());
                                            Location PlayerLocation = player.getLocation();
                                            placeholders.put("player_x", Integer.toString(PlayerLocation.getBlockX()));
                                            placeholders.put("player_y", Integer.toString(PlayerLocation.getBlockY()));
                                            placeholders.put("player_z", Integer.toString(PlayerLocation.getBlockZ()));
                                            placeholders.put("player_world", PlayerLocation.getWorld().getName());
                                            placeholders.put("claim_type", "item");
                                            placeholders.put("claim_value", ItemId);
                                            ExecuteEventCommands(ClaimEventCommands, placeholders);
                                        }
                                        else {
                                            player.sendMessage(MerchantConfiguration.IncorrectItemDialogue);
                                        }
                                        player.closeInventory();
                                    }
                                }
                                
                                else if (ClickedItemInteractionMenuKey.equals("money_icon")) {
                                    EconomyProvider EconomyProvider = EconomyShopGUIHook.getEcon(null);
                                    double ClaimCost = MerchantConfiguration.ClaimCost;
                                    if (EconomyProvider.getBalance(player) >= ClaimCost) {
                                        EconomyProvider.withdrawBalance(player, ClaimCost);
                                        Location PlayerLocation = player.getLocation();
                                        player.playSound(PlayerLocation, Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
                                        NPCData.remove("merchant_viewers");
                                        String NewNPCMerchantVariant = NPCMerchantVariant.replace("unclaimed", "claimed");
                                        NPCData.setPersistent("merchant_variant", NewNPCMerchantVariant);
                                        player.sendMessage(MerchantConfiguration.MoneyClaimDialogue);
                                        Map<String, String> placeholders = new HashMap<>();
                                        placeholders.put("npc_id", Integer.toString(NPCId));
                                        placeholders.put("merchant_id", NPCMerchantId);
                                        placeholders.put("merchant_name", MerchantConfiguration.name);
                                        placeholders.put("merchant_variant", NewNPCMerchantVariant);
                                        placeholders.put("merchant_shop", MerchantConfiguration.ClaimedShop);
                                        Location NPCLocation = npc.getStoredLocation();
                                        placeholders.put("merchant_x", Integer.toString(NPCLocation.getBlockX()));
                                        placeholders.put("merchant_y", Integer.toString(NPCLocation.getBlockY()));
                                        placeholders.put("merchant_z", Integer.toString(NPCLocation.getBlockZ()));
                                        placeholders.put("merchant_world", NPCLocation.getWorld().getName());
                                        placeholders.put("player", player.getName());
                                        placeholders.put("player_x", Integer.toString(PlayerLocation.getBlockX()));
                                        placeholders.put("player_y", Integer.toString(PlayerLocation.getBlockY()));
                                        placeholders.put("player_z", Integer.toString(PlayerLocation.getBlockZ()));
                                        placeholders.put("player_world", PlayerLocation.getWorld().getName());
                                        placeholders.put("claim_type", "money");
                                        placeholders.put("claim_value", Double.toString(ClaimCost));
                                        ExecuteEventCommands(ClaimEventCommands, placeholders);
                                    }
                                    else {
                                        player.sendMessage(MerchantConfiguration.InsufficientMoneyDialogue);
                                    }
                                    player.closeInventory();
                                }
    
                                else if (ClickedItemInteractionMenuKey.equals("follow_icon")) {
                                    String NewNPCMerchantVariant;
                                    if (NPCMerchantVariant.equals("unclaimed")) {
                                        player.sendMessage(MerchantConfiguration.UnclaimedFollowDialogue);
                                        NPCData.remove("merchant_viewers");
                                        NewNPCMerchantVariant = "unclaimed_moving";
                                    }
                                    else {
                                        player.sendMessage(MerchantConfiguration.ClaimedFollowDialogue);
                                        NewNPCMerchantVariant = "claimed_moving";
                                    }
                                    NPCData.setPersistent("merchant_variant", NewNPCMerchantVariant);
                                    npc.getOrAddTrait(FollowTrait.class).follow(player);
                                    player.closeInventory();
                                    Map<String, String> placeholders = new HashMap<>();
                                    placeholders.put("npc_id", Integer.toString(NPCId));
                                    placeholders.put("merchant_id", NPCMerchantId);
                                    placeholders.put("merchant_name", MerchantConfiguration.name);
                                    placeholders.put("merchant_variant", NewNPCMerchantVariant);
                                    placeholders.put("merchant_shop", MerchantConfiguration.ClaimedShop);
                                    Location NPCLocation = npc.getStoredLocation();
                                    placeholders.put("merchant_x", Integer.toString(NPCLocation.getBlockX()));
                                    placeholders.put("merchant_y", Integer.toString(NPCLocation.getBlockY()));
                                    placeholders.put("merchant_z", Integer.toString(NPCLocation.getBlockZ()));
                                    placeholders.put("merchant_world", NPCLocation.getWorld().getName());
                                    placeholders.put("player", player.getName());
                                    Location PlayerLocation = player.getLocation();
                                    placeholders.put("player_x", Integer.toString(PlayerLocation.getBlockX()));
                                    placeholders.put("player_y", Integer.toString(PlayerLocation.getBlockY()));
                                    placeholders.put("player_z", Integer.toString(PlayerLocation.getBlockZ()));
                                    placeholders.put("player_world", PlayerLocation.getWorld().getName());
                                    ExecuteEventCommands(FollowStartEventCommands, placeholders);
                                }
                                else if (ClickedItemInteractionMenuKey.equals("already_following_icon")) {
                                    player.closeInventory();
                                }
                                else if (ClickedItemInteractionMenuKey.equals("unfollow_icon")) {
                                    String NewNPCMerchantVariant;
                                    if (NPCMerchantVariant.equals("unclaimed_moving")) {
                                        NewNPCMerchantVariant = "unclaimed";
                                        NPCData.setPersistent("merchant_viewers", 0);
                                        npc.getOrAddTrait(Waypoints.class).setWaypointProvider("wander");
                                        player.sendMessage(MerchantConfiguration.UnclaimedUnfollowDialogue);
                                    }
                                    else {
                                        NewNPCMerchantVariant = "claimed";
                                        player.sendMessage(MerchantConfiguration.ClaimedUnfollowDialogue);
                                    }
                                    npc.getOrAddTrait(FollowTrait.class).follow(null);
                                    NPCData.setPersistent("merchant_variant", NewNPCMerchantVariant);
                                    Map<String, String> placeholders = new HashMap<>();
                                    placeholders.put("npc_id", Integer.toString(NPCId));
                                    placeholders.put("merchant_id", NPCMerchantId);
                                    placeholders.put("merchant_name", MerchantConfiguration.name);
                                    placeholders.put("merchant_variant", NewNPCMerchantVariant);
                                    placeholders.put("merchant_shop", MerchantConfiguration.ClaimedShop);
                                    Location NPCLocation = npc.getStoredLocation();
                                    placeholders.put("merchant_x", Integer.toString(NPCLocation.getBlockX()));
                                    placeholders.put("merchant_y", Integer.toString(NPCLocation.getBlockY()));
                                    placeholders.put("merchant_z", Integer.toString(NPCLocation.getBlockZ()));
                                    placeholders.put("merchant_world", NPCLocation.getWorld().getName());
                                    placeholders.put("player", player.getName());
                                    Location PlayerLocation = player.getLocation();
                                    placeholders.put("player_x", Integer.toString(PlayerLocation.getBlockX()));
                                    placeholders.put("player_y", Integer.toString(PlayerLocation.getBlockY()));
                                    placeholders.put("player_z", Integer.toString(PlayerLocation.getBlockZ()));
                                    placeholders.put("player_world", PlayerLocation.getWorld().getName());
                                    placeholders.put("unfollow_reason", "manual");
                                    ExecuteEventCommands(FollowStopEventCommands, placeholders);
                                    player.closeInventory();
                                }
                                else if (ClickedItemInteractionMenuKey.equals("health_icon")) {
                                    ItemStack ItemInHand = player.getInventory().getItemInMainHand();
                                    Material ItemType = ItemInHand.getType();
                                    int HealAmount = 0;
                                    if (ItemType == Material.COOKED_BEEF) {
                                        HealAmount = 4;
                                    }
                                    else if (ItemType == Material.COOKED_PORKCHOP) {
                                        HealAmount = 4;
                                    }
                                    else if (ItemType == Material.COOKED_MUTTON) {
                                        HealAmount = 3;
                                    }
                                    else if (ItemType == Material.COOKED_CHICKEN) {
                                        HealAmount = 3;
                                    }
                                    LivingEntity entity = (LivingEntity) npc.getEntity();
                                    double CurrentHealth = entity.getHealth();
                                    if (HealAmount != 0) {
                                        if (CurrentHealth < 20) {
                                            ItemInHand.setAmount(ItemInHand.getAmount() - 1);
                                            double NewHealth = Math.min(CurrentHealth + HealAmount, 20);
                                            entity.setHealth(NewHealth);
                                            inventory.setItem(36, CreateItem(Material.REDSTONE_BLOCK, Component.text("Health: " + String.format("%.1f", NewHealth) + "/20.0"), null, null, InteractionMenuItemKey, "health_icon"));
                                            if (NPCMerchantVariant.startsWith("unclaimed")) {
                                                player.sendMessage(MerchantConfiguration.UnclaimedHealDialogue);
                                            }
                                            else {
                                                player.sendMessage(MerchantConfiguration.ClaimedHealDialogue);
                                            }
                                            Map<String, String> placeholders = new HashMap<>();
                                            placeholders.put("npc_id", Integer.toString(NPCId));
                                            placeholders.put("merchant_id", NPCMerchantId);
                                            placeholders.put("merchant_name", MerchantConfiguration.name);
                                            placeholders.put("merchant_variant", NPCMerchantVariant);
                                            placeholders.put("merchant_shop", MerchantConfiguration.ClaimedShop);
                                            Location NPCLocation = npc.getStoredLocation();
                                            placeholders.put("merchant_x", Integer.toString(NPCLocation.getBlockX()));
                                            placeholders.put("merchant_y", Integer.toString(NPCLocation.getBlockY()));
                                            placeholders.put("merchant_z", Integer.toString(NPCLocation.getBlockZ()));
                                            placeholders.put("merchant_world", NPCLocation.getWorld().getName());
                                            placeholders.put("player", player.getName());
                                            Location PlayerLocation = player.getLocation();
                                            placeholders.put("player_x", Integer.toString(PlayerLocation.getBlockX()));
                                            placeholders.put("player_y", Integer.toString(PlayerLocation.getBlockY()));
                                            placeholders.put("player_z", Integer.toString(PlayerLocation.getBlockZ()));
                                            placeholders.put("player_world", PlayerLocation.getWorld().getName());
                                            placeholders.put("old_health", Double.toString(CurrentHealth));
                                            placeholders.put("new_health", Double.toString(NewHealth));
                                            ExecuteEventCommands(HealEventCommands, placeholders);
                                        }
                                        else {
                                            if (NPCMerchantVariant.startsWith("unclaimed")) {
                                                player.sendMessage(MerchantConfiguration.UnclaimedFullHealthDialogue);
                                            }
                                            else {
                                                player.sendMessage(MerchantConfiguration.ClaimedFullHealthDialogue);
                                            }
                                            player.closeInventory();
                                        }
                                    }
                                    else if (CurrentHealth == 20) {
                                        if (NPCMerchantVariant.startsWith("unclaimed")) {
                                            player.sendMessage(MerchantConfiguration.UnclaimedIncorrectFoodItemWhenFullHealthDialogue);
                                        }
                                        else {
                                            player.sendMessage(MerchantConfiguration.ClaimedIncorrectFoodItemWhenFullHealthDialogue);
                                        }
                                        player.closeInventory();
                                    }
                                    else {
                                        if (NPCMerchantVariant.startsWith("unclaimed")) {
                                            player.sendMessage(MerchantConfiguration.UnclaimedIcorrectFoodItemDialogue);
                                        }
                                        else {
                                            player.sendMessage(MerchantConfiguration.ClaimedIcorrectFoodItemDialogue);
                                        }
                                        player.closeInventory();
                                    }
                                }
                                else if (ClickedItemInteractionMenuKey.equals("previous_page")) {
                                    int CurrentPage = Integer.parseInt(PlainTextComponentSerializer.plainText().serialize(ClickedItem.getItemMeta().displayName()).split(" ")[4]);
                                    ItemConfiguration ItemConfiguration = GetItemConfiguration(MerchantConfiguration.items.get(CurrentPage - 1));
                                    inventory.setContents(ItemConfiguration.ItemCraftingRecipeGUI.getContents().clone());
                                    inventory.setItem(0, ItemConfiguration.item);
                                    inventory.setItem(36, CreateItem(Material.REDSTONE_BLOCK, Component.text("Health: " + String.format("%.1f", ((LivingEntity) npc.getEntity()).getHealth()) + "/20.0"), null, null, InteractionMenuItemKey, "health_icon"));
                                    if (CurrentPage != 1) {
                                        inventory.setItem(39, CreateItem(Material.RED_CONCRETE, Component.text("Go back to page " + (CurrentPage - 1)), null, null, InteractionMenuItemKey, "previous_page"));
                                    }
                                    inventory.setItem(41, CreateItem(Material.LIME_CONCRETE, Component.text("Go to page " + (CurrentPage + 1)), null, null, InteractionMenuItemKey, "next_page"));
                                }
                                else if (ClickedItemInteractionMenuKey.equals("next_page")) {
                                    int CurrentPage = Integer.parseInt(PlainTextComponentSerializer.plainText().serialize(ClickedItem.getItemMeta().displayName()).split(" ")[3]);
                                    ItemConfiguration ItemConfiguration = GetItemConfiguration(MerchantConfiguration.items.get(CurrentPage - 1));
                                    inventory.setContents(ItemConfiguration.ItemCraftingRecipeGUI.getContents().clone());
                                    inventory.setItem(0, ItemConfiguration.item);
                                    inventory.setItem(36, CreateItem(Material.REDSTONE_BLOCK, Component.text("Health: " + String.format("%.1f", ((LivingEntity) npc.getEntity()).getHealth()) + "/20.0"), null, null, InteractionMenuItemKey, "health_icon"));
                                    inventory.setItem(39, CreateItem(Material.RED_CONCRETE, Component.text("Go back to page " + (CurrentPage - 1)), null, null, InteractionMenuItemKey, "previous_page"));
                                    if (MerchantConfiguration.items.size() != CurrentPage) {
                                        inventory.setItem(41, CreateItem(Material.LIME_CONCRETE, Component.text("Go to page " + (CurrentPage + 1)), null, null, InteractionMenuItemKey, "next_page"));
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else if (OwnerString.endsWith(" Unclaimed Test Interaction Menu GUI")) {
                String[] OwnerStringParts = OwnerString.split(" ");
                ItemStack ClickedItem = event.getCurrentItem();
                if (ClickedItem != null) {
                    String ClickedItemInteractionMenuKey = ClickedItem.getItemMeta().getPersistentDataContainer().get(InteractionMenuItemKey, PersistentDataType.STRING);
                    if (ClickedItemInteractionMenuKey != null) {
                        MerchantConfiguration MerchantConfiguration = GetMerchantConfiguration(OwnerStringParts[2]);
                        int ClickedItemSlot = event.getRawSlot();
                        if (ClickedItemInteractionMenuKey.equals("item_icon")) {
                            inventory.setItem(ClickedItemSlot, MerchantConfiguration.MoneyIcon);
                        }
                        else if (ClickedItemInteractionMenuKey.equals("money_icon")) {
                            inventory.setItem(ClickedItemSlot, MerchantConfiguration.ItemIcon);
                        }
                        else if (ClickedItemInteractionMenuKey.equals("follow_icon")) {
                            inventory.setItem(ClickedItemSlot, MerchantConfiguration.UnclaimedAlreadyFollowingIcon);
                        }
                        else if (ClickedItemInteractionMenuKey.equals("already_following_icon")) {
                            inventory.setItem(ClickedItemSlot, MerchantConfiguration.UnclaimedUnfollowIcon);
                        }
                        else if (ClickedItemInteractionMenuKey.equals("unfollow_icon")) {
                            inventory.setItem(ClickedItemSlot, MerchantConfiguration.UnclaimedFollowIcon);
                        }
                    }
                }
            }
            else if (OwnerString.endsWith(" Claimed Test Interaction Menu GUI")) {
                String[] OwnerStringParts = OwnerString.split(" ");
                ItemStack ClickedItem = event.getCurrentItem();
                if (ClickedItem != null) {
                    String ClickedItemInteractionMenuKey = ClickedItem.getItemMeta().getPersistentDataContainer().get(InteractionMenuItemKey, PersistentDataType.STRING);
                    if (ClickedItemInteractionMenuKey != null) {
                        MerchantConfiguration MerchantConfiguration = GetMerchantConfiguration(OwnerStringParts[2]);
                        int ClickedItemSlot = event.getRawSlot();
                        if (ClickedItemInteractionMenuKey.equals("follow_icon")) {
                            inventory.setItem(ClickedItemSlot, MerchantConfiguration.ClaimedAlreadyFollowingIcon);
                        }
                        else if (ClickedItemInteractionMenuKey.equals("already_following_icon")) {
                            inventory.setItem(ClickedItemSlot, MerchantConfiguration.ClaimedUnfollowIcon);
                        }
                        else if (ClickedItemInteractionMenuKey.equals("unfollow_icon")) {
                            inventory.setItem(ClickedItemSlot, MerchantConfiguration.ClaimedFollowIcon);
                        }
                    }
                }
            }
        }
    }

    @EventHandler
    public void OnInventoryClose(InventoryCloseEvent event) {
        Player player = (Player) event.getPlayer();
        InventoryHolder owner = event.getInventory().getHolder();
        if (owner != null) {
            String OwnerClassName = owner.getClass().getSimpleName();
            if (owner instanceof InventoryOwner) {
                String OwnerString = ((InventoryOwner) owner).owner;
                if (!OwnerString.equals("Wandering Merchants Item Crafting GUI") && !OwnerString.endsWith("Test Interaction Menu GUI")) {
                    String[] OwnerStringParts = OwnerString.split(" ");
                    NPC npc = CitizensAPI.getNPCRegistry().getById(Integer.parseInt(OwnerStringParts[2]));
                    if (npc != null) {
                        MetadataStore NPCData = npc.data();
                        String NPCMerchantVariant = NPCData.get("merchant_variant");
                        if (OwnerStringParts[3].equals(NPCMerchantVariant) && NPCMerchantVariant.equals("unclaimed") && !player.hasMetadata("viewing_merchant")) {
                            int NPCMerchantViewers = (int) NPCData.get("merchant_viewers") - 1;
                            if (NPCMerchantViewers < 0) {
                                NPCMerchantViewers = 0;
                            }
                            NPCData.setPersistent("merchant_viewers", NPCMerchantViewers);
                            if (NPCMerchantViewers == 0) {
                                npc.getOrAddTrait(Waypoints.class).setWaypointProvider("wander");
                            }
                        }
                    }
                }
            }
            else if (OwnerClassName.equals("ShopPage") || OwnerClassName.equals("TransactionMenu") || OwnerClassName.equals("SellGUI")) {
                if (player.hasMetadata("viewing_merchant")) {
                    int NPCId = player.getMetadata("viewing_merchant").get(0).asInt();
                    player.removeMetadata("viewing_merchant", this);
                    NPC npc = CitizensAPI.getNPCRegistry().getById(NPCId);
                    if (npc != null) {
                        MetadataStore NPCData = npc.data();
                        int NPCMerchantViewers = (int) NPCData.get("merchant_viewers") - 1;
                        if (NPCMerchantViewers < 0) {
                            NPCMerchantViewers = 0;
                        }
                        NPCData.setPersistent("merchant_viewers", NPCMerchantViewers);
                        if (NPCMerchantViewers == 0) {
                            npc.getOrAddTrait(Waypoints.class).setWaypointProvider("wander");
                        }
                    }
                }

                if (OwnerClassName.equals("SellGUI")) {
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        if (player.isOnline()) {
                            if (player.hasMetadata("sellgui_permission_container")) {
                                PermissionAttachment permission = (PermissionAttachment) player.getMetadata("sellgui_permission_container").get(0).value();
                                player.removeAttachment(permission);
                                player.removeMetadata("sellgui_permission_container", Plugin.this);
                                player.recalculatePermissions();
                            }
                        }
                    }, SellGUIPermissionRevokeDelay);
                }
            }
        }
    }
    @EventHandler
    public void OnPlayerQuit(PlayerQuitEvent event) {
        Player QuittingPlayer = event.getPlayer();
        String QuittingPlayerName = QuittingPlayer.getName();
        for (NPC npc: CitizensAPI.getNPCRegistry()) {
            MetadataStore NPCData = npc.data();
            if (NPCData.has("merchant_id")) {
                Entity following = npc.getOrAddTrait(FollowTrait.class).getFollowing();
                if (following != null && following.getName().equals(QuittingPlayerName)) {
                    String NPCMerchantId = NPCData.get("merchant_id");
                    String NewNPCMerchantVariant;
                    if (NPCData.get("merchant_variant").equals("unclaimed_moving")) {
                        NewNPCMerchantVariant = "unclaimed";
                        NPCData.setPersistent("merchant_viewers", 0);
                        npc.getOrAddTrait(Waypoints.class).setWaypointProvider("wander");
                    }
                    else {
                        NewNPCMerchantVariant = "claimed";
                    }
                    npc.getOrAddTrait(FollowTrait.class).follow(null);
                    NPCData.setPersistent("merchant_variant", NewNPCMerchantVariant);
                    Map<String, String> placeholders = new HashMap<>();
                    placeholders.put("npc_id", Integer.toString(npc.getId()));
                    placeholders.put("merchant_id", NPCMerchantId);
                    MerchantConfiguration MerchantConfiguration = GetMerchantConfiguration(NPCMerchantId);
                    placeholders.put("merchant_name", MerchantConfiguration.name);
                    placeholders.put("merchant_variant", NewNPCMerchantVariant);
                    placeholders.put("merchant_shop", MerchantConfiguration.ClaimedShop);
                    Location NPCLocation = npc.getStoredLocation();
                    placeholders.put("merchant_x", Integer.toString(NPCLocation.getBlockX()));
                    placeholders.put("merchant_y", Integer.toString(NPCLocation.getBlockY()));
                    placeholders.put("merchant_z", Integer.toString(NPCLocation.getBlockZ()));
                    placeholders.put("merchant_world", NPCLocation.getWorld().getName());
                    Location QuittingPlayerLocation = QuittingPlayer.getLocation();
                    placeholders.put("player", QuittingPlayerName);
                    placeholders.put("player_x", Integer.toString(QuittingPlayerLocation.getBlockX()));
                    placeholders.put("player_y", Integer.toString(QuittingPlayerLocation.getBlockY()));
                    placeholders.put("player_z", Integer.toString(QuittingPlayerLocation.getBlockZ()));
                    placeholders.put("player_world", QuittingPlayerLocation.getWorld().getName());
                    placeholders.put("unfollow_reason", "player_leave");
                    ExecuteEventCommands(FollowStopEventCommands, placeholders);
                }
            }
        }
    }

    @EventHandler
    public void OnPlayerNPCDeath(PlayerDeathEvent event) {
        Player KilledEntity = event.getEntity();
        NPC npc = CitizensAPI.getNPCRegistry().getNPC(KilledEntity);
        if (npc != null) {
            MetadataStore NPCData = npc.data();
            String NPCMerchantId = NPCData.get("merchant_id");
            if (NPCMerchantId != null) {
                Location NPCLocation = npc.getStoredLocation();
                boolean EndsWith_Moving = false;
                Entity FollowingPlayer = null;
                String NPCMerchantVariant = NPCData.get("merchant_variant");
                if (NPCMerchantVariant.endsWith("_moving")) {
                    EndsWith_Moving = true;
                    FollowingPlayer = npc.getOrAddTrait(FollowTrait.class).getFollowing();
                }
                npc.destroy();
                if (SuppressMerchantDeathMessage) {
                    event.deathMessage(null);
                }
                Map<String, String> placeholders = new HashMap<>();
                placeholders.put("npc_id", Integer.toString(npc.getId()));
                placeholders.put("merchant_id", NPCMerchantId);
                placeholders.put("merchant_name", npc.getName());
                placeholders.put("merchant_variant", NPCMerchantVariant);
                MerchantConfiguration MerchantConfiguration = GetMerchantConfiguration(NPCMerchantId);
                placeholders.put("merchant_shop", MerchantConfiguration.ClaimedShop);
                placeholders.put("merchant_x", Integer.toString(NPCLocation.getBlockX()));
                placeholders.put("merchant_y", Integer.toString(NPCLocation.getBlockY()));
                placeholders.put("merchant_z", Integer.toString(NPCLocation.getBlockZ()));
                placeholders.put("merchant_world", NPCLocation.getWorld().getName());
                Player killer = KilledEntity.getKiller();
                if (killer != null) {
                    Location KillerLocation = killer.getLocation();
                    placeholders.put("player", killer.getName());
                    placeholders.put("player_x", Integer.toString(KillerLocation.getBlockX()));
                    placeholders.put("player_y", Integer.toString(KillerLocation.getBlockY()));
                    placeholders.put("player_z", Integer.toString(KillerLocation.getBlockZ()));
                    placeholders.put("player_world", KillerLocation.getWorld().getName());
                }
                ExecuteEventCommands(DeathEventCommands, placeholders);
                if (EndsWith_Moving) {
                    Location FollowingPlayerLocation = FollowingPlayer.getLocation();
                    placeholders.put("player", FollowingPlayer.getName());
                    placeholders.put("player_x", Integer.toString(FollowingPlayerLocation.getBlockX()));
                    placeholders.put("player_y", Integer.toString(FollowingPlayerLocation.getBlockY()));
                    placeholders.put("player_z", Integer.toString(FollowingPlayerLocation.getBlockZ()));
                    placeholders.put("player_world", FollowingPlayerLocation.getWorld().getName());
                    placeholders.put("unfollow_reason", "merchant_death");
                    ExecuteEventCommands(FollowStopEventCommands, placeholders);
                }
            }
        }
        else {
            for (NPC ServerNPC : CitizensAPI.getNPCRegistry()) {
                MetadataStore ServerNPCData = ServerNPC.data();
                String ServerNPCVariant = ServerNPCData.get("merchant_variant");
                if (ServerNPCVariant != null && ServerNPCVariant.endsWith("_moving")) {
                    String PlayerName = KilledEntity.getName();
                    String FollowingName = ServerNPC.getOrAddTrait(FollowTrait.class).getFollowing().getName();
                    if (FollowingName.equals(PlayerName)) {
                        String ServerNPCMerchantId = ServerNPCData.get("merchant_id");
                        String NewServerNPCMerchantVariant;
                        if (ServerNPCVariant.equals("unclaimed_moving")) {
                            NewServerNPCMerchantVariant = "unclaimed";
                            ServerNPCData.setPersistent("merchant_viewers", 0);
                            ServerNPC.getOrAddTrait(Waypoints.class).setWaypointProvider("wander");
                        }
                        else {
                            NewServerNPCMerchantVariant = "claimed";
                        }
                        ServerNPC.getOrAddTrait(FollowTrait.class).follow(null);
                        ServerNPCData.setPersistent("merchant_variant", NewServerNPCMerchantVariant);
                        MerchantConfiguration MerchantConfiguration = GetMerchantConfiguration(ServerNPCMerchantId);
                        if (MerchantConfiguration != null) {
                            Location NPCLocation = ServerNPC.getStoredLocation();
                            Location PlayerLocation = KilledEntity.getLocation();
                            Map<String, String> placeholders = new HashMap<>();
                            placeholders.put("npc_id", Integer.toString(ServerNPC.getId()));
                            placeholders.put("merchant_id", ServerNPCMerchantId);
                            placeholders.put("merchant_name", MerchantConfiguration.name);
                            placeholders.put("merchant_variant", NewServerNPCMerchantVariant);
                            placeholders.put("merchant_shop", MerchantConfiguration.ClaimedShop);
                            placeholders.put("merchant_x", Integer.toString(NPCLocation.getBlockX()));
                            placeholders.put("merchant_y", Integer.toString(NPCLocation.getBlockY()));
                            placeholders.put("merchant_z", Integer.toString(NPCLocation.getBlockZ()));
                            placeholders.put("merchant_world", NPCLocation.getWorld().getName());
                            placeholders.put("player", KilledEntity.getName());
                            placeholders.put("player_x", Integer.toString(PlayerLocation.getBlockX()));
                            placeholders.put("player_y", Integer.toString(PlayerLocation.getBlockY()));
                            placeholders.put("player_z", Integer.toString(PlayerLocation.getBlockZ()));
                            placeholders.put("player_world", PlayerLocation.getWorld().getName());
                            placeholders.put("unfollow_reason", "player_death");
                            ExecuteEventCommands(FollowStopEventCommands, placeholders);
                        }
                    }
                }
            }
        }
    }
    @EventHandler
    public void OnPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (UpdateStatus.startsWith("There is a new version available: v") && player.hasPermission("wanderingmerchants.wm")) {
            player.sendMessage(Component.text("[Wandering Merchants] " + UpdateStatus, NamedTextColor.YELLOW));
        }
    }
    @Override
    public void onDisable() {
        getLogger().info("Wandering Merchants v1.2.2 has been disabled");
    }
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player CommandExecutor) {
            if (CommandExecutor.hasPermission("wanderingmerchants.wm")) {
                if (args.length != 0) {
                    if (args[0].equals("spawn")) {
                        if (args.length == 2 || args.length == 3) {
                            MerchantConfiguration MerchantConfiguration = GetMerchantConfiguration(args[1]);
                            if (MerchantConfiguration != null) {
                                Player player;
                                if (args.length == 3) {
                                    player = Bukkit.getPlayer(args[2]);
                                }
                                else {
                                    player = CommandExecutor;
                                }
                                if (player != null) {
                                    CreateMerchant(MerchantConfiguration, player.getLocation(), player, "at_player");
                                    if (args.length == 3) {
                                        CommandExecutor.sendMessage(Component.text("Spawned " + MerchantConfiguration.id + " at " + player.getName() + "'s location", NamedTextColor.GOLD));
                                    }
                                    else {
                                        CommandExecutor.sendMessage(Component.text("Spawned " + MerchantConfiguration.id, NamedTextColor.GOLD));
                                    }
                                }
                                else {
                                    CommandExecutor.sendMessage(Component.text("Unknown player: " + args[2], NamedTextColor.RED));
                                }

                            }
                            else {
                                CommandExecutor.sendMessage(Component.text("Unknown merchant: " + args[1], NamedTextColor.RED));
                            }
                        }
                        else {
                            CommandExecutor.sendMessage(Component.text("Usage: /wm spawn <merchant id> [player]", NamedTextColor.RED));
                        }
                    }
                    else if (args[0].equals("give")) {
                        if (args.length == 2 || args.length == 3) {
                            ItemConfiguration ItemConfiguration = GetItemConfiguration(args[1]);
                            if (ItemConfiguration != null) {
                                Player player;
                                if (args.length == 3) {
                                    player = Bukkit.getPlayer(args[2]);
                                }
                                else {
                                    player = CommandExecutor;
                                }
                                if (player != null) {
                                    if (player.getInventory().addItem(ItemConfiguration.item).isEmpty()) {
                                        if (args.length == 3) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Gave a ", NamedTextColor.GOLD)).append(ItemConfiguration.name).append(Component.text(" to " + player.getName(), NamedTextColor.GOLD)));
                                        }
                                        else {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Gave a ", NamedTextColor.GOLD)).append(ItemConfiguration.name).append(Component.text("", NamedTextColor.GOLD)));
                                        }
                                    }
                                    else {
                                        if (args.length == 3) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Cannot give ", NamedTextColor.RED)).append(ItemConfiguration.name).append(Component.text(" to " + player.getName() + ", their inventory is full", NamedTextColor.RED)));
                                        }
                                        else {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Cannot give ", NamedTextColor.RED)).append(ItemConfiguration.name).append(Component.text(", your inventory is full", NamedTextColor.RED)));
                                        }
                                    }
                                }
                                else {
                                    CommandExecutor.sendMessage(Component.text("Unknown player: " + args[2], NamedTextColor.RED));
                                }
                            }
                            else {
                                CommandExecutor.sendMessage(Component.text("Unknown item: " + args[1], NamedTextColor.RED));
                            }
                        }
                        else {
                            CommandExecutor.sendMessage(Component.text("Usage: /wm give <item id> [player]", NamedTextColor.RED));
                        }
                    }
                    else if (args[0].equals("recipe")) {
                        if (args.length == 2 || args.length == 3) {
                            ItemConfiguration ItemConfiguration = GetItemConfiguration(args[1]);
                            if (ItemConfiguration != null) {
                                Player player;
                                if (args.length == 3) {
                                    player = Bukkit.getPlayer(args[2]);
                                }
                                else {
                                    player = CommandExecutor;
                                }
                                if (player != null) {
                                    player.openInventory(ItemConfiguration.ItemCraftingRecipeGUI);
                                    if (args.length == 3) {
                                        CommandExecutor.sendMessage(Component.empty().append(Component.text("Opened crafting recipe GUI of ", NamedTextColor.GOLD)).append(ItemConfiguration.name).append(Component.text(" for " + player.getName(), NamedTextColor.GOLD)));
                                    }
                                    else {
                                        CommandExecutor.sendMessage(Component.empty().append(Component.text("Opened crafting recipe GUI of ", NamedTextColor.GOLD)).append(ItemConfiguration.name));
                                    }
                                }
                                else {
                                    CommandExecutor.sendMessage(Component.text("Unknown player: " + args[2], NamedTextColor.RED));
                                }
                            }
                            else {
                                CommandExecutor.sendMessage(Component.text("Unknown merchant: " + args[1], NamedTextColor.RED));
                            }
                        }
                        else {
                            CommandExecutor.sendMessage(Component.text("Usage: /wm recipe <merchant id> [player]", NamedTextColor.RED));
                        }
                    }
                    else if (args[0].equals("get")) {
                        if (args.length == 2 || args.length == 3 || args.length == 4) {
                            if (args[1].equals("general_config")) {
                                if (args.length == 2) {
                                    CommandExecutor.sendMessage(Component.text("---------- General Config ----------", NamedTextColor.GOLD));
                                    CommandExecutor.sendMessage(Component.empty().append(Component.text("Merchant Despawn Check Frequency: ", NamedTextColor.GOLD)).append(Component.text(Long.toString(MerchantDespawnCheckFrequency) + " seconds")));
                                    CommandExecutor.sendMessage(Component.empty().append(Component.text("Sell GUI Permission Revoke Delay: ", NamedTextColor.GOLD)).append(Component.text(Long.toString(SellGUIPermissionRevokeDelay) + " ticks")));
                                    CommandExecutor.sendMessage(Component.empty().append(Component.text("Suppress Merchant Death Message: ", NamedTextColor.GOLD)).append(Component.text(Boolean.toString(SuppressMerchantDeathMessage))));
                                    CommandExecutor.sendMessage(Component.empty().append(Component.text("No Permission Message: ", NamedTextColor.GOLD)).append(NoPermissionMessage));
                                    if (ItemCraftingNotAllowedMessage != null) {
                                        CommandExecutor.sendMessage(Component.empty().append(Component.text("Item Crafting Not Allowed Message: ", NamedTextColor.GOLD)).append(ItemCraftingNotAllowedMessage));
                                    }
                                    else {
                                        CommandExecutor.sendMessage(Component.empty().append(Component.text("Item Crafting Not Allowed Message: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                    }
                                }
                                else {
                                    CommandExecutor.sendMessage(Component.text("Usage: /wm get general_config", NamedTextColor.RED));
                                }
                            }
                            else if (args[1].equals("worlds_config")) {
                                if (args.length == 3) {
                                    boolean WorldFound = false;
                                    for (WorldConfiguration WorldConfiguration: worlds) {
                                        if (WorldConfiguration.name.equals(args[2])) {
                                            WorldFound = true;
                                            CommandExecutor.sendMessage(Component.text("---------- Worlds Config ----------", NamedTextColor.GOLD));
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Merchant Spawn Frequency: ", NamedTextColor.GOLD)).append(Component.text(Integer.toString(WorldConfiguration.MerchantSpawnFrequency) + " seconds")));
                                            CommandExecutor.sendMessage(Component.text("--- Merchant Data ---", NamedTextColor.GOLD));
                                            for (WorldMerchantConfiguration WorldMerchantConfiguration: WorldConfiguration.UsedMerchants) {
                                                CommandExecutor.sendMessage(Component.empty());
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Merchant ID: ", NamedTextColor.GOLD)).append(Component.text(WorldMerchantConfiguration.id)));
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Rarity: ", NamedTextColor.GOLD)).append(Component.text(Integer.toString(WorldMerchantConfiguration.rarity))));
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Enabled: ", NamedTextColor.GOLD)).append(Component.text(Boolean.toString(WorldMerchantConfiguration.enabled))));
                                            }
                                            break;
                                        }
                                    }
                                    if (!WorldFound) {
                                        CommandExecutor.sendMessage(Component.text("World " + args[2] + " is not configured in the config", NamedTextColor.YELLOW));
                                    }
                                }
                                else {
                                    CommandExecutor.sendMessage(Component.text("Usage: /wm get worlds_config <world name>", NamedTextColor.RED));
                                }
                            }
                            else if (args[1].equals("item_config")) {
                                if (args.length == 3) {
                                    ItemConfiguration ItemConfiguration = GetItemConfiguration(args[2]);
                                    if (ItemConfiguration != null) {
                                        CommandExecutor.sendMessage(Component.empty().append(Component.text("---------- Item Config ", NamedTextColor.GOLD)).append(Component.text("(" + args[2] + ")")).append(Component.text(" ----------", NamedTextColor.GOLD)));
                                        CommandExecutor.sendMessage(Component.empty().append(Component.text("Name: ", NamedTextColor.GOLD)).append(ItemConfiguration.name));
                                        if (ItemConfiguration.lore == null) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Lore: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                        }
                                        else {
                                            CommandExecutor.sendMessage(Component.text("Lore:", NamedTextColor.GOLD));
                                            for (int i = 0; i < ItemConfiguration.lore.size(); i++) {
                                                CommandExecutor.sendMessage(ItemConfiguration.lore.get(i));
                                            }
                                        }
                                        CommandExecutor.sendMessage(Component.empty().append(Component.text("Custom Model Data: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(ItemConfiguration.CustomModelData))));
                                        CommandExecutor.sendMessage(Component.empty().append(Component.text("Item Crafting Recipe: ", NamedTextColor.GOLD)).append(Component.text("[View Recipe]", NamedTextColor.AQUA).clickEvent(ClickEvent.runCommand("/wm recipe " + ItemConfiguration.id))));
                                        if (ItemConfiguration.worlds.isEmpty()) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Worlds: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                        }
                                        else {
                                            CommandExecutor.sendMessage(Component.text("Worlds:", NamedTextColor.GOLD));
                                            for (int i = 0; i < ItemConfiguration.worlds.size(); i++) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text(Integer.toString(i + 1) + ") ", NamedTextColor.GOLD)).append(Component.text(ItemConfiguration.worlds.get(i))));
                                            }
                                        }
                                    }
                                    else {
                                        CommandExecutor.sendMessage(Component.text("Unknown item: " + args[2], NamedTextColor.YELLOW));
                                    }
                                }
                                else {
                                    CommandExecutor.sendMessage(Component.text("Usage: /wm get item_config <item id>", NamedTextColor.RED));
                                }
                            }
                            else if (args[1].equals("merchants_config")) {
                                if (args.length == 4) {
                                    MerchantConfiguration MerchantConfiguration = GetMerchantConfiguration(args[2]);
                                    if (MerchantConfiguration != null) {
                                        CommandExecutor.sendMessage(Component.empty().append(Component.text("---------- Merchant Data ", NamedTextColor.GOLD)).append(Component.text("(" + args[2] + ")")).append(Component.text(" ----------", NamedTextColor.GOLD)));
                                        if (args[3].equals("name")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Name: ", NamedTextColor.GOLD)).append(Component.text(MerchantConfiguration.name)));
                                        }
                                        else if (args[3].equals("skin_value")) {
                                            String SkinValue = MerchantConfiguration.SkinValue;
                                            if (SkinValue == null) {
                                                SkinValue = "null";
                                            }
                                            else {
                                                SkinValue = SkinValue.substring(0, Math.min(20, SkinValue.length())) + "...";
                                            }
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Skin Value: ", NamedTextColor.GOLD)).append(Component.text(SkinValue)));
                                        }
                                        else if (args[3].equals("skin_signature")) {
                                            String SkinSignature = MerchantConfiguration.SkinSignature;
                                            if (SkinSignature == null) {
                                                SkinSignature = "null";
                                            }
                                            else {
                                                SkinSignature = SkinSignature.substring(0, Math.min(20, SkinSignature.length())) + "...";
                                            }
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Skin Signature: ", NamedTextColor.GOLD)).append(Component.text(SkinSignature)));
                                        }
                                        else if (args[3].equals("spawn_text")) {
                                            if (MerchantConfiguration.SpawnText == null) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Spawn Text: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                            }
                                            else {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Spawn Text: ", NamedTextColor.GOLD)).append(MerchantConfiguration.SpawnText));
                                            }
                                        }
                                        else if (args[3].equals("glow")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Glow: ", NamedTextColor.GOLD)).append(Component.text(Boolean.toString(MerchantConfiguration.glow))));
                                        }
                                        else if (args[3].equals("spawn_radius")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Spawn Radius: ", NamedTextColor.GOLD)).append(Component.text(MerchantConfiguration.SpawnRadius + " blocks")));
                                        }
                                        else if (args[3].equals("despawn_time")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Despawn Time: ", NamedTextColor.GOLD)).append(Component.text(MerchantConfiguration.DespawnTime + " seconds")));
                                        }
                                        else if (args[3].equals("claim_type")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claim Type: ", NamedTextColor.GOLD)).append(Component.text(MerchantConfiguration.ClaimType)));
                                        }
                                        else if (args[3].equals("items")) {
                                            CommandExecutor.sendMessage(Component.text("Items:", NamedTextColor.GOLD));
                                            for (int i = 0; i < MerchantConfiguration.items.size(); i++) {
                                                String item = MerchantConfiguration.items.get(i);
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text(Integer.toString(i + 1) + ") ", NamedTextColor.GOLD)).append(Component.text(item)).clickEvent(ClickEvent.runCommand("/wm get item_config " + item)).hoverEvent(HoverEvent.showText(Component.text("Right click to get more information", NamedTextColor.GOLD))));
                                            }
                                        }
                                        else if (args[3].equals("claim_cost")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claim Cost: ", NamedTextColor.GOLD)).append(Component.text(Double.toString(MerchantConfiguration.ClaimCost))));
                                        }
                                        else if (args[3].equals("unclaimed.lost_distance")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Lost Distance: ", NamedTextColor.GOLD)).append(Component.text(Integer.toString(MerchantConfiguration.UnclaimedLostDistance))));
                                        }
                                        else if (args[3].equals("unclaimed.interaction_dialogue")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Interaction Dialogue: ", NamedTextColor.GOLD)).append(MerchantConfiguration.UnclaimedInteractionDialogue));
                                        }
                                        else if (args[3].equals("unclaimed.item_claim_dialogue")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Item Claim Dialogue: ", NamedTextColor.GOLD)).append(MerchantConfiguration.ItemClaimDialogue));
                                        }
                                        else if (args[3].equals("unclaimed.incorrect_item_dialogue")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Incorrect Item Dialogue: ", NamedTextColor.GOLD)).append(MerchantConfiguration.IncorrectItemDialogue));
                                        }
                                        else if (args[3].equals("unclaimed.money_claim_dialogue")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Money Claim Dialogue: ", NamedTextColor.GOLD)).append(MerchantConfiguration.MoneyClaimDialogue));
                                        }
                                        else if (args[3].equals("unclaimed.insufficient_money_dialogue")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Insufficient Money Dialogue: ", NamedTextColor.GOLD)).append(MerchantConfiguration.InsufficientMoneyDialogue));
                                        }
                                        else if (args[3].equals("unclaimed.follow_dialogue")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Follow Dialogue: ", NamedTextColor.GOLD)).append(MerchantConfiguration.UnclaimedFollowDialogue));
                                        }
                                        else if (args[3].equals("unclaimed.unfollow_dialogue")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Unfollow Dialogue: ", NamedTextColor.GOLD)).append(MerchantConfiguration.UnclaimedUnfollowDialogue));
                                        }
                                        else if (args[3].equals("unclaimed.stuck_dialogue")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Stuck Dialogue: ", NamedTextColor.GOLD)).append(MerchantConfiguration.UnclaimedStuckDialogue));
                                        }
                                        else if (args[3].equals("unclaimed.lost_dialogue")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Lost Dialogue: ", NamedTextColor.GOLD)).append(MerchantConfiguration.UnclaimedLostDialogue));
                                        }
                                        else if (args[3].equals("unclaimed.heal_dialogue")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Heal Dialogue: ", NamedTextColor.GOLD)).append(MerchantConfiguration.UnclaimedHealDialogue));
                                        }
                                        else if (args[3].equals("unclaimed.incorrect_food_item_dialogue")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Incorrect Food Item Dialogue: ", NamedTextColor.GOLD)).append(MerchantConfiguration.UnclaimedIcorrectFoodItemDialogue));
                                        }
                                        else if (args[3].equals("unclaimed.full_health_dialogue")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Full Health Dialogue: ", NamedTextColor.GOLD)).append(MerchantConfiguration.UnclaimedFullHealthDialogue));
                                        }
                                        else if (args[3].equals("unclaimed.incorrect_food_item_when_full_health_dialogue")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Incorrect Food Item When Full Health Dialogue: ", NamedTextColor.GOLD)).append(MerchantConfiguration.UnclaimedIncorrectFoodItemWhenFullHealthDialogue));
                                        }
                                        else if (args[3].equals("unclaimed.shop")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Shop: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.UnclaimedShop))));
                                        }
                                        else if (args[3].equals("unclaimed.interaction_icon")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Interaction Icon Material: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.UnclaimedInteractionIconMaterial))));
                                            if (MerchantConfiguration.UnclaimedInteractionIconName == null) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Interaction Icon Name: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                            }
                                            else {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Interaction Icon Name: ", NamedTextColor.GOLD)).append(MerchantConfiguration.UnclaimedInteractionIconName));
                                            }
                                            CommandExecutor.sendMessage(Component.text("Unclaimed Interaction Icon Lore:", NamedTextColor.GOLD));
                                            if (MerchantConfiguration.UnclaimedInteractionIconLore != null) {
                                                for (int i = 0; i < MerchantConfiguration.UnclaimedInteractionIconLore.size(); i++) {
                                                    CommandExecutor.sendMessage(MerchantConfiguration.UnclaimedInteractionIconLore.get(i));
                                                }
                                            }
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Interaction Icon Custom Model Data: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.UnclaimedInteractionIconCustomModelData))));
                                        }
                                        else if (args[3].equals("unclaimed.shop_icon")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Shop Icon Material: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.UnclaimedShopIconMaterial))));
                                            if (MerchantConfiguration.UnclaimedShopIconName == null) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Shop Icon Name: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                            }
                                            else {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Shop Icon Name: ", NamedTextColor.GOLD)).append(MerchantConfiguration.UnclaimedShopIconName));
                                            }
                                            CommandExecutor.sendMessage(Component.text("Unclaimed Shop Icon Lore:", NamedTextColor.GOLD));
                                            if (MerchantConfiguration.UnclaimedShopIconLore != null) {
                                                for (int i = 0; i < MerchantConfiguration.UnclaimedShopIconLore.size(); i++) {
                                                    CommandExecutor.sendMessage(MerchantConfiguration.UnclaimedShopIconLore.get(i));
                                                }
                                            }
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Shop Icon Custom Model Data: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.UnclaimedShopIconCustomModelData))));
                                        }
                                        else if (args[3].equals("unclaimed.sellgui_icon")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed SellGUI Icon Material: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.UnclaimedSellGUIIconMaterial))));
                                            if (MerchantConfiguration.UnclaimedSellGUIIconName == null) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed SellGUI Icon Name: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                            }
                                            else {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed SellGUI Icon Name: ", NamedTextColor.GOLD)).append(MerchantConfiguration.UnclaimedSellGUIIconName));
                                            }
                                            CommandExecutor.sendMessage(Component.text("Unclaimed SellGUI Icon Lore:", NamedTextColor.GOLD));
                                            if (MerchantConfiguration.UnclaimedSellGUIIconLore != null) {
                                                for (int i = 0; i < MerchantConfiguration.UnclaimedSellGUIIconLore.size(); i++) {
                                                    CommandExecutor.sendMessage(MerchantConfiguration.UnclaimedSellGUIIconLore.get(i));
                                                }
                                            }
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed SellGUI Icon Custom Model Data: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.UnclaimedSellGUIIconCustomModelData))));
                                        }
                                        else if (args[3].equals("unclaimed.item_icon")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Item Icon Material: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.ItemIconMaterial))));
                                            if (MerchantConfiguration.ItemIconName == null) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Item Icon Name: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                            }
                                            else {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Item Icon Name: ", NamedTextColor.GOLD)).append(MerchantConfiguration.ItemIconName));
                                            }
                                            CommandExecutor.sendMessage(Component.text("Unclaimed Item Icon Lore:", NamedTextColor.GOLD));
                                            if (MerchantConfiguration.ItemIconLore != null) {
                                                for (int i = 0; i < MerchantConfiguration.ItemIconLore.size(); i++) {
                                                    CommandExecutor.sendMessage(MerchantConfiguration.ItemIconLore.get(i));
                                                }
                                            }
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Item Icon Custom Model Data: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.ItemIconCustomModelData))));
                                        }
                                        else if (args[3].equals("unclaimed.money_icon")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Money Icon Material: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.MoneyIconMaterial))));
                                            if (MerchantConfiguration.MoneyIconName == null) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Money Icon Name: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                            }
                                            else {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Money Icon Name: ", NamedTextColor.GOLD)).append(MerchantConfiguration.MoneyIconName));
                                            }
                                            CommandExecutor.sendMessage(Component.text("Unclaimed Money Icon Lore:", NamedTextColor.GOLD));
                                            if (MerchantConfiguration.MoneyIconLore != null) {
                                                for (int i = 0; i < MerchantConfiguration.MoneyIconLore.size(); i++) {
                                                    CommandExecutor.sendMessage(MerchantConfiguration.MoneyIconLore.get(i));
                                                }
                                            }
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Money Icon Custom Model Data: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.MoneyIconCustomModelData))));
                                        }
                                        else if (args[3].equals("unclaimed.follow_icon")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Follow Icon Material: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.UnclaimedFollowIconMaterial))));
                                            if (MerchantConfiguration.UnclaimedFollowIconName == null) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Follow Icon Name: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                            }
                                            else {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Follow Icon Name: ", NamedTextColor.GOLD)).append(MerchantConfiguration.UnclaimedFollowIconName));
                                            }
                                            CommandExecutor.sendMessage(Component.text("Unclaimed Follow Icon Lore:", NamedTextColor.GOLD));
                                            if (MerchantConfiguration.UnclaimedFollowIconLore != null) {
                                                for (int i = 0; i < MerchantConfiguration.UnclaimedFollowIconLore.size(); i++) {
                                                    CommandExecutor.sendMessage(MerchantConfiguration.UnclaimedFollowIconLore.get(i));
                                                }
                                            }
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Follow Icon Custom Model Data: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.UnclaimedFollowIconCustomModelData))));
                                        }
                                        else if (args[3].equals("unclaimed.already_following_icon")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Already Following Icon Material: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.UnclaimedAlreadyFollowingIconMaterial))));
                                            if (MerchantConfiguration.UnclaimedAlreadyFollowingIconName == null) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Already Following Icon Name: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                            }
                                            else {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Already Following Icon Name: ", NamedTextColor.GOLD)).append(MerchantConfiguration.UnclaimedAlreadyFollowingIconName));
                                            }
                                            CommandExecutor.sendMessage(Component.text("Unclaimed Already Following Icon Lore:", NamedTextColor.GOLD));
                                            if (MerchantConfiguration.UnclaimedAlreadyFollowingIconLore != null) {
                                                for (int i = 0; i < MerchantConfiguration.UnclaimedAlreadyFollowingIconLore.size(); i++) {
                                                    CommandExecutor.sendMessage(MerchantConfiguration.UnclaimedAlreadyFollowingIconLore.get(i));
                                                }
                                            }
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Already Following Icon Custom Model Data: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.UnclaimedAlreadyFollowingIconCustomModelData))));
                                        }
                                        else if (args[3].equals("unclaimed.unfollow_icon")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Unfollow Icon Material: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.UnclaimedUnfollowIconMaterial))));
                                            if (MerchantConfiguration.UnclaimedUnfollowIconName == null) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Unfollow Icon Name: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                            }
                                            else {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Unfollow Icon Name: ", NamedTextColor.GOLD)).append(MerchantConfiguration.UnclaimedUnfollowIconName));
                                            }
                                            CommandExecutor.sendMessage(Component.text("Unclaimed Unfollow Icon Lore:", NamedTextColor.GOLD));
                                            if (MerchantConfiguration.UnclaimedUnfollowIconLore != null) {
                                                for (int i = 0; i < MerchantConfiguration.UnclaimedUnfollowIconLore.size(); i++) {
                                                    CommandExecutor.sendMessage(MerchantConfiguration.UnclaimedUnfollowIconLore.get(i));
                                                }
                                            }
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Unclaimed Unfollow Icon Custom Model Data: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.UnclaimedUnfollowIconCustomModelData))));
                                        }
                                        else if (args[3].equals("unclaimed.interaction_menu")) {
                                            CommandExecutor.sendMessage(Component.text("Opening unclaimed interaction menu"));
                                            Inventory GUI = Bukkit.createInventory(new InventoryOwner("Wandering Merchants " + MerchantConfiguration.id + " Unclaimed Test Interaction Menu GUI"), 45, Component.text(MerchantConfiguration.name));
                                            for (Map.Entry<Integer, String> IconEntry : MerchantConfiguration.UnclaimedInteractionMenu.entrySet()) {
                                                int slot = IconEntry.getKey();
                                                String icon = IconEntry.getValue();
                                                if (icon.equals("interaction_icon")) {
                                                    GUI.setItem(slot, MerchantConfiguration.UnclaimedInteractionIcon);
                                                }
                                                else if (icon.equals("shop_icon")) {
                                                    GUI.setItem(slot, MerchantConfiguration.UnclaimedShopIcon);
                                                }
                                                else if (icon.equals("sellgui_icon")) {
                                                    GUI.setItem(slot, MerchantConfiguration.UnclaimedSellGUIIcon);
                                                }
                                                else if (icon.equals("claim_action")) {
                                                    if (MerchantConfiguration.ClaimType.equals("item")) {
                                                        GUI.setItem(slot, MerchantConfiguration.ItemIcon);
                                                    }
                                                    else {
                                                        GUI.setItem(slot, MerchantConfiguration.MoneyIcon);
                                                    }
                                                }
                                                else if (icon.equals("follow_state")) {
                                                    GUI.setItem(slot, MerchantConfiguration.UnclaimedFollowIcon);
                                                }
                                            }
                                            GUI.setItem(36, CreateItem(Material.REDSTONE_BLOCK, Component.text("Health: 20.0/20.0"), null, null, null, null));
                                            CommandExecutor.openInventory(GUI);
                                        }
                                        else if (args[3].equals("claimed.lost_distance")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Lost Distance: ", NamedTextColor.GOLD)).append(Component.text(Integer.toString(MerchantConfiguration.ClaimedLostDistance))));
                                        }
                                        else if (args[3].equals("claimed.interaction_dialogue")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Interaction Dialogue: ", NamedTextColor.GOLD)).append(MerchantConfiguration.ClaimedInteractionDialogue));
                                        }
                                        else if (args[3].equals("claimed.follow_dialogue")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Follow Dialogue: ", NamedTextColor.GOLD)).append(MerchantConfiguration.ClaimedFollowDialogue));
                                        }
                                        else if (args[3].equals("claimed.unfollow_dialogue")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Unfollow Dialogue: ", NamedTextColor.GOLD)).append(MerchantConfiguration.ClaimedUnfollowDialogue));
                                        }
                                        else if (args[3].equals("claimed.stuck_dialogue")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Stuck Dialogue: ", NamedTextColor.GOLD)).append(MerchantConfiguration.ClaimedStuckDialogue));
                                        }
                                        else if (args[3].equals("claimed.lost_dialogue")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Lost Dialogue: ", NamedTextColor.GOLD)).append(MerchantConfiguration.ClaimedLostDialogue));
                                        }
                                        else if (args[3].equals("claimed.heal_dialogue")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Heal Dialogue: ", NamedTextColor.GOLD)).append(MerchantConfiguration.ClaimedHealDialogue));
                                        }
                                        else if (args[3].equals("claimed.incorrect_food_item_dialogue")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Incorrect Food Item Dialogue: ", NamedTextColor.GOLD)).append(MerchantConfiguration.ClaimedIcorrectFoodItemDialogue));
                                        }
                                        else if (args[3].equals("claimed.full_health_dialogue")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Full Health Dialogue: ", NamedTextColor.GOLD)).append(MerchantConfiguration.ClaimedFullHealthDialogue));
                                        }
                                        else if (args[3].equals("claimed.incorrect_food_item_when_full_health_dialogue")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Incorrect Food Item When Full Health Dialogue: ", NamedTextColor.GOLD)).append(MerchantConfiguration.ClaimedIncorrectFoodItemWhenFullHealthDialogue));
                                        }
                                        else if (args[3].equals("claimed.shop")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Shop: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.ClaimedShop))));
                                        }
                                        else if (args[3].equals("claimed.interaction_icon")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Interaction Icon Material: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.ClaimedInteractionIconMaterial))));
                                            if (MerchantConfiguration.ClaimedInteractionIconName == null) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Interaction Icon Name: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                            }
                                            else {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Interaction Icon Name: ", NamedTextColor.GOLD)).append(MerchantConfiguration.ClaimedInteractionIconName));
                                            }
                                            CommandExecutor.sendMessage(Component.text("Claimed Interaction Icon Lore:", NamedTextColor.GOLD));
                                            if (MerchantConfiguration.ClaimedInteractionIconLore != null) {
                                                for (int i = 0; i < MerchantConfiguration.ClaimedInteractionIconLore.size(); i++) {
                                                    CommandExecutor.sendMessage(MerchantConfiguration.ClaimedInteractionIconLore.get(i));
                                                }
                                            }
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Interaction Icon Custom Model Data: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.ClaimedInteractionIconCustomModelData))));
                                        }
                                        else if (args[3].equals("claimed.shop_icon")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Shop Icon Material: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.ClaimedShopIconMaterial))));
                                            if (MerchantConfiguration.ClaimedShopIconName == null) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Shop Icon Name: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                            }
                                            else {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Shop Icon Name: ", NamedTextColor.GOLD)).append(MerchantConfiguration.ClaimedShopIconName));
                                            }
                                            CommandExecutor.sendMessage(Component.text("Claimed Shop Icon Lore:", NamedTextColor.GOLD));
                                            if (MerchantConfiguration.ClaimedShopIconLore != null) {
                                                for (int i = 0; i < MerchantConfiguration.ClaimedShopIconLore.size(); i++) {
                                                    CommandExecutor.sendMessage(MerchantConfiguration.ClaimedShopIconLore.get(i));
                                                }
                                            }
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Shop Icon Custom Model Data: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.ClaimedShopIconCustomModelData))));
                                        }
                                        else if (args[3].equals("claimed.sellgui_icon")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed SellGUI Icon Material: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.ClaimedSellGUIIconMaterial))));
                                            if (MerchantConfiguration.ClaimedSellGUIIconName == null) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed SellGUI Icon Name: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                            }
                                            else {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed SellGUI Icon Name: ", NamedTextColor.GOLD)).append(MerchantConfiguration.ClaimedSellGUIIconName));
                                            }
                                            CommandExecutor.sendMessage(Component.text("Claimed SellGUI Icon Lore:", NamedTextColor.GOLD));
                                            if (MerchantConfiguration.ClaimedSellGUIIconLore != null) {
                                                for (int i = 0; i < MerchantConfiguration.ClaimedSellGUIIconLore.size(); i++) {
                                                    CommandExecutor.sendMessage(MerchantConfiguration.ClaimedSellGUIIconLore.get(i));
                                                }
                                            }
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed SellGUI Icon Custom Model Data: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.ClaimedSellGUIIconCustomModelData))));
                                        }
                                        else if (args[3].equals("claimed.follow_icon")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Follow Icon Material: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.ClaimedFollowIconMaterial))));
                                            if (MerchantConfiguration.ClaimedFollowIconName == null) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Follow Icon Name: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                            }
                                            else {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Follow Icon Name: ", NamedTextColor.GOLD)).append(MerchantConfiguration.ClaimedFollowIconName));
                                            }
                                            CommandExecutor.sendMessage(Component.text("Claimed Follow Icon Lore:", NamedTextColor.GOLD));
                                            if (MerchantConfiguration.ClaimedFollowIconLore != null) {
                                                for (int i = 0; i < MerchantConfiguration.ClaimedFollowIconLore.size(); i++) {
                                                    CommandExecutor.sendMessage(MerchantConfiguration.ClaimedFollowIconLore.get(i));
                                                }
                                            }
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Follow Icon Custom Model Data: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.ClaimedFollowIconCustomModelData))));
                                        }
                                        else if (args[3].equals("claimed.already_following_icon")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Already Following Icon Material: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.ClaimedAlreadyFollowingIconMaterial))));
                                            if (MerchantConfiguration.ClaimedAlreadyFollowingIconName == null) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Already Following Icon Name: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                            }
                                            else {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Already Following Icon Name: ", NamedTextColor.GOLD)).append(MerchantConfiguration.ClaimedAlreadyFollowingIconName));
                                            }
                                            CommandExecutor.sendMessage(Component.text("Claimed Already Following Icon Lore:", NamedTextColor.GOLD));
                                            if (MerchantConfiguration.ClaimedAlreadyFollowingIconLore != null) {
                                                for (int i = 0; i < MerchantConfiguration.ClaimedAlreadyFollowingIconLore.size(); i++) {
                                                    CommandExecutor.sendMessage(MerchantConfiguration.ClaimedAlreadyFollowingIconLore.get(i));
                                                }
                                            }
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Already Following Icon Custom Model Data: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.ClaimedAlreadyFollowingIconCustomModelData))));
                                        }
                                        else if (args[3].equals("claimed.unfollow_icon")) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Unfollow Icon Material: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.ClaimedUnfollowIconMaterial))));
                                            if (MerchantConfiguration.ClaimedUnfollowIconName == null) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Unfollow Icon Name: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                            }
                                            else {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Unfollow Icon Name: ", NamedTextColor.GOLD)).append(MerchantConfiguration.ClaimedUnfollowIconName));
                                            }
                                            CommandExecutor.sendMessage(Component.text("Claimed Unfollow Icon Lore:", NamedTextColor.GOLD));
                                            if (MerchantConfiguration.ClaimedUnfollowIconLore != null) {
                                                for (int i = 0; i < MerchantConfiguration.ClaimedUnfollowIconLore.size(); i++) {
                                                    CommandExecutor.sendMessage(MerchantConfiguration.ClaimedUnfollowIconLore.get(i));
                                                }
                                            }
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Claimed Unfollow Icon Custom Model Data: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(MerchantConfiguration.ClaimedUnfollowIconCustomModelData))));
                                        }
                                        else if (args[3].equals("claimed.interaction_menu")) {
                                            CommandExecutor.sendMessage(Component.text("Opening claimed interaction menu"));
                                            Inventory GUI = Bukkit.createInventory(new InventoryOwner("Wandering Merchants " + MerchantConfiguration.id + " Claimed Test Interaction Menu GUI"), 45, Component.text(MerchantConfiguration.name));
                                            for (Map.Entry<Integer, String> IconEntry : MerchantConfiguration.ClaimedInteractionMenu.entrySet()) {
                                                int slot = IconEntry.getKey();
                                                String icon = IconEntry.getValue();
                                                if (icon.equals("interaction_icon")) {
                                                    GUI.setItem(slot, MerchantConfiguration.ClaimedInteractionIcon);
                                                }
                                                else if (icon.equals("shop_icon")) {
                                                    GUI.setItem(slot, MerchantConfiguration.ClaimedShopIcon);
                                                }
                                                else if (icon.equals("sellgui_icon")) {
                                                    GUI.setItem(slot, MerchantConfiguration.ClaimedSellGUIIcon);
                                                }
                                                else if (icon.equals("follow_state")) {
                                                    GUI.setItem(slot, MerchantConfiguration.ClaimedFollowIcon);
                                                }
                                            }
                                            GUI.setItem(36, CreateItem(Material.REDSTONE_BLOCK, Component.text("Health: 20.0/20.0"), null, null, null, null));
                                            CommandExecutor.openInventory(GUI);
                                        }
                                        else {
                                            CommandExecutor.sendMessage(Component.text("Unknown merchant config field: " + args[3], NamedTextColor.RED));
                                        }
                                    }
                                    else {
                                        CommandExecutor.sendMessage(Component.text("Unknown merchant: " + args[2], NamedTextColor.RED));
                                    }
                                }
                                else {
                                    CommandExecutor.sendMessage(Component.text("Usage: /wm get merchants_config <merchant id> <field>", NamedTextColor.RED));
                                }
                            }
                            else if (args[1].equals("events_config")) {
                                CommandExecutor.sendMessage(Component.text("---------- Events Config ----------", NamedTextColor.GOLD));
                                if (args.length == 2) {
                                    if (SpawnEventCommands != null) {
                                        CommandExecutor.sendMessage(Component.text("on_spawn:", NamedTextColor.GOLD));
                                        for (int i = 0; i < SpawnEventCommands.size(); i++) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text(Integer.toString(i + 1) + ") ", NamedTextColor.GOLD)).append(Component.text(SpawnEventCommands.get(i))));
                                        }
                                    }
                                    else {
                                        CommandExecutor.sendMessage(Component.empty().append(Component.text("on_spawn: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                    }
                                    if (DespawnEventCommands != null) {
                                        CommandExecutor.sendMessage(Component.text("on_despawn:", NamedTextColor.GOLD));
                                        for (int i = 0; i < DespawnEventCommands.size(); i++) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text(Integer.toString(i + 1) + ") ", NamedTextColor.GOLD)).append(Component.text(DespawnEventCommands.get(i))));
                                        }
                                    }
                                    else {
                                        CommandExecutor.sendMessage(Component.empty().append(Component.text("on_despawn: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                    }
                                    if (DeathEventCommands != null) {
                                        CommandExecutor.sendMessage(Component.text("on_death:", NamedTextColor.GOLD));
                                        for (int i = 0; i < DeathEventCommands.size(); i++) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text(Integer.toString(i + 1) + ") ", NamedTextColor.GOLD)).append(Component.text(DeathEventCommands.get(i))));
                                        }
                                    }
                                    else {
                                        CommandExecutor.sendMessage(Component.empty().append(Component.text("on_death: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                    }
                                    if (ClickEventCommands != null) {
                                        CommandExecutor.sendMessage(Component.text("on_click:", NamedTextColor.GOLD));
                                        for (int i = 0; i < ClickEventCommands.size(); i++) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text(Integer.toString(i + 1) + ") ", NamedTextColor.GOLD)).append(Component.text(ClickEventCommands.get(i))));
                                        }
                                    }
                                    else {
                                        CommandExecutor.sendMessage(Component.empty().append(Component.text("on_click: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                    }
                                    if (ClaimEventCommands != null) {
                                        CommandExecutor.sendMessage(Component.text("on_claim:", NamedTextColor.GOLD));
                                        for (int i = 0; i < ClaimEventCommands.size(); i++) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text(Integer.toString(i + 1) + ") ", NamedTextColor.GOLD)).append(Component.text(ClaimEventCommands.get(i))));
                                        }
                                    }
                                    else {
                                        CommandExecutor.sendMessage(Component.empty().append(Component.text("on_claim: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                    }
                                    if (HealEventCommands != null) {
                                        CommandExecutor.sendMessage(Component.text("on_heal:", NamedTextColor.GOLD));
                                        for (int i = 0; i < HealEventCommands.size(); i++) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text(Integer.toString(i + 1) + ") ", NamedTextColor.GOLD)).append(Component.text(HealEventCommands.get(i))));
                                        }
                                    }
                                    else {
                                        CommandExecutor.sendMessage(Component.empty().append(Component.text("on_heal: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                    }
                                    if (ItemCraftEventCommands != null) {
                                        CommandExecutor.sendMessage(Component.text("on_item_craft:", NamedTextColor.GOLD));
                                        for (int i = 0; i < ItemCraftEventCommands.size(); i++) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text(Integer.toString(i + 1) + ") ", NamedTextColor.GOLD)).append(Component.text(ItemCraftEventCommands.get(i))));
                                        }
                                    }
                                    else {
                                        CommandExecutor.sendMessage(Component.empty().append(Component.text("on_item_craft: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                    }
                                    if (FollowStartEventCommands != null) {
                                        CommandExecutor.sendMessage(Component.text("on_follow_start:", NamedTextColor.GOLD));
                                        for (int i = 0; i < FollowStartEventCommands.size(); i++) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text(Integer.toString(i + 1) + ") ", NamedTextColor.GOLD)).append(Component.text(FollowStartEventCommands.get(i))));
                                        }
                                    }
                                    else {
                                        CommandExecutor.sendMessage(Component.empty().append(Component.text("on_follow_start: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                    }
                                    if (FollowStopEventCommands != null) {
                                        CommandExecutor.sendMessage(Component.text("on_follow_stop:", NamedTextColor.GOLD));
                                        for (int i = 0; i < FollowStopEventCommands.size(); i++) {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text(Integer.toString(i + 1) + ") ", NamedTextColor.GOLD)).append(Component.text(FollowStopEventCommands.get(i))));
                                        }
                                    }
                                    else {
                                        CommandExecutor.sendMessage(Component.empty().append(Component.text("on_follow_stop: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                    }
                                }
                                else {
                                    if (args[2].equals("on_spawn")) {
                                        if (SpawnEventCommands != null) {
                                            CommandExecutor.sendMessage(Component.text("on_spawn:", NamedTextColor.GOLD));
                                            for (int i = 0; i < SpawnEventCommands.size(); i++) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text(Integer.toString(i + 1) + ") ", NamedTextColor.GOLD)).append(Component.text(SpawnEventCommands.get(i))));
                                            }
                                        }
                                        else {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("on_spawn: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                        }
                                    }
                                    else if (args[2].equals("on_despawn")) {
                                        if (DespawnEventCommands != null) {
                                            CommandExecutor.sendMessage(Component.text("on_despawn:", NamedTextColor.GOLD));
                                            for (int i = 0; i < DespawnEventCommands.size(); i++) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text(Integer.toString(i + 1) + ") ", NamedTextColor.GOLD)).append(Component.text(DespawnEventCommands.get(i))));
                                            }
                                        }
                                        else {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("on_despawn: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                        }
                                    }
                                    else if (args[2].equals("on_death")) {
                                        if (DeathEventCommands != null) {
                                            CommandExecutor.sendMessage(Component.text("on_death:", NamedTextColor.GOLD));
                                            for (int i = 0; i < DeathEventCommands.size(); i++) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text(Integer.toString(i + 1) + ") ", NamedTextColor.GOLD)).append(Component.text(DeathEventCommands.get(i))));
                                            }
                                        }
                                        else {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("on_death: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                        }
                                    }
                                    else if (args[2].equals("on_click")) {
                                        if (ClickEventCommands != null) {
                                            CommandExecutor.sendMessage(Component.text("on_click:", NamedTextColor.GOLD));
                                            for (int i = 0; i < ClickEventCommands.size(); i++) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text(Integer.toString(i + 1) + ") ", NamedTextColor.GOLD)).append(Component.text(ClickEventCommands.get(i))));
                                            }
                                        }
                                        else {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("on_click: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                        }
                                    }
                                    else if (args[2].equals("on_claim")) {
                                        if (ClaimEventCommands != null) {
                                            CommandExecutor.sendMessage(Component.text("on_claim:", NamedTextColor.GOLD));
                                            for (int i = 0; i < ClaimEventCommands.size(); i++) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text(Integer.toString(i + 1) + ") ", NamedTextColor.GOLD)).append(Component.text(ClaimEventCommands.get(i))));
                                            }
                                        }
                                        else {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("on_claim: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                        }
                                    }
                                    else if (args[2].equals("on_heal")) {
                                        if (HealEventCommands != null) {
                                            CommandExecutor.sendMessage(Component.text("on_heal:", NamedTextColor.GOLD));
                                            for (int i = 0; i < HealEventCommands.size(); i++) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text(Integer.toString(i + 1) + ") ", NamedTextColor.GOLD)).append(Component.text(HealEventCommands.get(i))));
                                            }
                                        }
                                        else {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("on_heal: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                        }
                                    }
                                    else if (args[2].equals("on_item_craft")) {
                                        if (ItemCraftEventCommands != null) {
                                            CommandExecutor.sendMessage(Component.text("on_item_craft:", NamedTextColor.GOLD));
                                            for (int i = 0; i < ItemCraftEventCommands.size(); i++) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text(Integer.toString(i + 1) + ") ", NamedTextColor.GOLD)).append(Component.text(ItemCraftEventCommands.get(i))));
                                            }
                                        }
                                        else {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("on_item_craft: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                        }
                                    }
                                    else if (args[2].equals("on_follow_start")) {
                                        if (FollowStartEventCommands != null) {
                                            CommandExecutor.sendMessage(Component.text("on_follow_start:", NamedTextColor.GOLD));
                                            for (int i = 0; i < FollowStartEventCommands.size(); i++) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text(Integer.toString(i + 1) + ") ", NamedTextColor.GOLD)).append(Component.text(FollowStartEventCommands.get(i))));
                                            }
                                        }
                                        else {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("on_follow_start: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                        }
                                    }
                                    else if (args[2].equals("on_follow_stop")) {
                                        if (FollowStopEventCommands != null) {
                                            CommandExecutor.sendMessage(Component.text("on_follow_stop:", NamedTextColor.GOLD));
                                            for (int i = 0; i < FollowStopEventCommands.size(); i++) {
                                                CommandExecutor.sendMessage(Component.empty().append(Component.text(Integer.toString(i + 1) + ") ", NamedTextColor.GOLD)).append(Component.text(FollowStopEventCommands.get(i))));
                                            }
                                        }
                                        else {
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("on_follow_stop: ", NamedTextColor.GOLD)).append(Component.text("null")));
                                        }
                                    }
                                    else {
                                        CommandExecutor.sendMessage(Component.text("Unknown event: " + args[2], NamedTextColor.RED));
                                        CommandExecutor.sendMessage(Component.text("Usage: /wm get events_config [on_spawn|on_despawn|on_death|on_click|on_claim|on_heal|on_item_craft|on_follow_start|on_follow_stop]", NamedTextColor.RED));
                                    }
                                }
                            }
                            else if (args[1].equals("npc_data")) {
                                if (args.length == 3) {
                                    try {
                                        NPC npc = CitizensAPI.getNPCRegistry().getById(Integer.parseInt(args[2]));
                                        if (npc != null) {
                                            MetadataStore NPCData = npc.data();
                                            CommandExecutor.sendMessage(Component.text("---------- NPC Data ----------", NamedTextColor.GOLD));
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("merchant_id: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf((Object) NPCData.get("merchant_id")))));
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("merchant_variant: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf((Object) NPCData.get("merchant_variant")))));
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("merchant_viewers: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf((Object) NPCData.get("merchant_viewers")))));
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("creation_time: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf((Object) NPCData.get("creation_time")))));
                                            Entity following = npc.getOrAddTrait(FollowTrait.class).getFollowing();
                                            String FollowingName;
                                            if (following != null) {
                                                FollowingName = following.getName();
                                            }
                                            else {
                                                FollowingName = "null";
                                            }
                                            CommandExecutor.sendMessage(Component.empty().append(Component.text("Currently following: ", NamedTextColor.GOLD)).append(Component.text(FollowingName)));
                                        }
                                        else {
                                            CommandExecutor.sendMessage(Component.text("Unknown NPC id: " + args[2], NamedTextColor.RED));
                                        }
                                    }
                                    catch (Exception e) {
                                        CommandExecutor.sendMessage(Component.text("Invalid NPC id: " + args[2] + ", " + e, NamedTextColor.RED));
                                    }
                                }
                                else {
                                    CommandExecutor.sendMessage(Component.text("Usage: /wm get npc_data <npc id>", NamedTextColor.RED));
                                }
                            }
                            else if (args[1].equals("item_data")) {
                                if (args.length == 2) {
                                    ItemStack ItemInHand = CommandExecutor.getInventory().getItemInMainHand();
                                    ItemMeta meta = ItemInHand.getItemMeta();
                                    if (meta != null) {
                                        String ItemId = meta.getPersistentDataContainer().get(MerchantItemKey, PersistentDataType.STRING);
                                        List<String> CustomModelData = meta.getCustomModelDataComponent().getStrings();
                                        String CMDS;
                                        if (!CustomModelData.isEmpty()) {
                                            CMDS = CustomModelData.get(0); 
                                        }
                                        else {
                                            CMDS = "null";
                                        }
                                        CommandExecutor.sendMessage(Component.text("---------- Item Data ----------", NamedTextColor.GOLD));
                                        CommandExecutor.sendMessage(Component.empty().append(Component.text("Item ID: ", NamedTextColor.GOLD)).append(Component.text(String.valueOf(ItemId))));
                                        CommandExecutor.sendMessage(Component.empty().append(Component.text("Custom Model Data: ", NamedTextColor.GOLD)).append(Component.text(CMDS)));
                                    }
                                    else {
                                        CommandExecutor.sendMessage(Component.text("Your hand is empty", NamedTextColor.RED));
                                    }
                                }
                                else {
                                    CommandExecutor.sendMessage(Component.text("Usage: /wm get item_data", NamedTextColor.RED));
                                }
                            }
                            else {
                                CommandExecutor.sendMessage(Component.text("Invalid subcommand: " + args[1], NamedTextColor.RED));
                                CommandExecutor.sendMessage(Component.text("Usage: /wm get <general_config|worlds_config|merchants_config|events_config|npc_data|item_data>", NamedTextColor.RED));
                            }
                        }
                        else {
                            CommandExecutor.sendMessage(Component.text("Usage: /wm get <general_config|worlds_config|merchants_config|events_config|npc_data|item_data>", NamedTextColor.RED));
                        }
                    }
                    else if (args[0].equals("set")) {
                        if (args.length == 4 || args.length == 5) {
                            if (args[1].equals("npc_data")) {
                                if (args.length == 5) {
                                    try {
                                        NPC npc = CitizensAPI.getNPCRegistry().getById(Integer.parseInt(args[2]));
                                        if (npc != null) {
                                            MetadataStore NPCData = npc.data();
                                            if (args[3].equals("merchant_id")) {
                                                if (args[4].equals("NULL")) {
                                                    NPCData.remove("merchant_id");
                                                    CommandExecutor.sendMessage(Component.text("Removed merchant_id", NamedTextColor.GOLD));
                                                }
                                                else {
                                                    NPCData.setPersistent("merchant_id", args[4]);
                                                    CommandExecutor.sendMessage(Component.text("Set merchant_id to " + args[4], NamedTextColor.GOLD));
                                                }
                                            }
                                            else if (args[3].equals("merchant_variant")) {
                                                if (args[4].equals("NULL")) {
                                                    NPCData.remove("merchant_variant");
                                                    CommandExecutor.sendMessage(Component.text("Removed merchant_variant", NamedTextColor.GOLD));
                                                }
                                                else if (args[4].equals("unclaimed") || args[4].equals("unclaimed_moving") || args[4].equals("claimed") || args[4].equals("claimed_moving")) {
                                                    NPCData.setPersistent("merchant_variant", args[4]);
                                                    CommandExecutor.sendMessage(Component.text("Set merchant_variant to " + args[4], NamedTextColor.GOLD));
                                                }
                                                else {
                                                    CommandExecutor.sendMessage(Component.text("Invalid merchant_variant: " + args[4], NamedTextColor.RED));
                                                    CommandExecutor.sendMessage(Component.text("Usage: /wm set npc_data <npc id> merchant_variant <unclaimed|unclaimed_moving|claimed|claimed_moving|NULL>", NamedTextColor.RED));
                                                }
                                            }
                                            else if (args[3].equals("merchant_viewers")) {
                                                if (args[4].equals("NULL")) {
                                                    NPCData.remove("merchant_viewers");
                                                    CommandExecutor.sendMessage(Component.text("Removed merchant_viewers", NamedTextColor.GOLD));
                                                }
                                                else {
                                                    try {
                                                        NPCData.setPersistent("merchant_viewers", Integer.parseInt(args[4]));
                                                        CommandExecutor.sendMessage(Component.text("Set merchant_viewers to: " + args[4], NamedTextColor.GOLD));
                                                    }
                                                    catch (Exception e) {
                                                        CommandExecutor.sendMessage(Component.text("Invalid merchant_viewers: " + args[4], NamedTextColor.RED));
                                                        CommandExecutor.sendMessage(Component.text("merchant_viewers must be an integer", NamedTextColor.RED));
                                                    }
                                                }
                                            }
                                            else if (args[3].equals("creation_time")) {
                                                if (args[4].equals("NULL")) {
                                                    NPCData.remove("creation_time");
                                                    CommandExecutor.sendMessage(Component.text("Removed creation_time", NamedTextColor.GOLD));
                                                }
                                                else {
                                                    try {
                                                        NPCData.setPersistent("creation_time", Long.parseLong(args[4]));
                                                        CommandExecutor.sendMessage(Component.text("Set creation_time to " + args[4], NamedTextColor.GOLD));
                                                    }
                                                    catch (Exception e) {
                                                        CommandExecutor.sendMessage(Component.text("Invalid creation_time: " + args[4], NamedTextColor.RED));
                                                        CommandExecutor.sendMessage(Component.text("creation_time must be a long", NamedTextColor.RED));
                                                    }
                                                }
                                            }
                                            else if (args[3].equals("following")) {
                                                if (args[4].equals("NULL")) {
                                                    npc.getOrAddTrait(FollowTrait.class).follow(null);
                                                    CommandExecutor.sendMessage(Component.text("The NPC is no longer following anyone", NamedTextColor.GOLD));
                                                }
                                                else {
                                                    Player player = Bukkit.getPlayer(args[4]);
                                                    if (player != null) {
                                                        npc.getOrAddTrait(FollowTrait.class).follow(player);
                                                        CommandExecutor.sendMessage(Component.text("The NPC is now following " + player.getName(), NamedTextColor.GOLD));
                                                    }
                                                    else {
                                                        CommandExecutor.sendMessage(Component.text("Unknown player: " + args[4], NamedTextColor.RED));
                                                    }
                                                }
                                            }
                                            else {
                                                CommandExecutor.sendMessage(Component.text("Invalid subcommand: " + args[3], NamedTextColor.RED));
                                                CommandExecutor.sendMessage(Component.text("Usage: /wm set npc_data <npc id> <merchant_id|merchant_variant|merchant_viewers|creation_time|following> <value|player|NULL>", NamedTextColor.RED));
                                            }
                                        }
                                        else {
                                            CommandExecutor.sendMessage(Component.text("Unknown NPC id: " + args[2], NamedTextColor.RED));
                                        }
                                    }
                                    catch (Exception e) {
                                        CommandExecutor.sendMessage(Component.text("Invalid NPC id: " + args[2], NamedTextColor.RED));
                                    }
                                }
                                else {
                                    CommandExecutor.sendMessage(Component.text("Usage: /wm set npc_data <npc id> <merchant_id|merchant_variant|merchant_viewers|creation_time|following> <value|player|NULL>", NamedTextColor.RED));
                                }
                            }
                            else if (args[1].equals("item_data")) {
                                if (args.length == 4) {
                                    if (args[2].equals("item_id") || args[2].equals("cmd")) {
                                        ItemStack ItemInHand = CommandExecutor.getInventory().getItemInMainHand();
                                        ItemMeta meta = ItemInHand.getItemMeta();
                                        if (meta != null) {
                                            if (args[2].equals("item_id")) {
                                                PersistentDataContainer PDC = meta.getPersistentDataContainer();
                                                if (args[3].equals("NULL")) {
                                                    PDC.remove(MerchantItemKey);
                                                    CommandExecutor.sendMessage(Component.text("Removed item ID", NamedTextColor.GOLD));
                                                }
                                                else {
                                                    PDC.set(MerchantItemKey, PersistentDataType.STRING, args[3]);
                                                    CommandExecutor.sendMessage(Component.text("Item ID set to: " + args[3], NamedTextColor.GOLD));
                                                }
                                            }
                                            else {
                                                CustomModelDataComponent CMDS = meta.getCustomModelDataComponent();
                                                if (args[3].equals("NULL")) {
                                                    CMDS.setStrings(List.of());
                                                    CommandExecutor.sendMessage(Component.text("Removed custom model data", NamedTextColor.GOLD));
                                                }
                                                else {
                                                    CMDS.setStrings(List.of(args[3]));
                                                    CommandExecutor.sendMessage(Component.text("Custom model data set to: " + args[3], NamedTextColor.GOLD));
                                                }
                                                meta.setCustomModelDataComponent(CMDS);
                                            }
                                            ItemInHand.setItemMeta(meta);
                                        }
                                        else {
                                            CommandExecutor.sendMessage(Component.text("Your hand is empty", NamedTextColor.RED));
                                        }
                                    }
                                    else {
                                        CommandExecutor.sendMessage(Component.text("Invalid subcommand: " + args[2], NamedTextColor.RED));
                                        CommandExecutor.sendMessage(Component.text("Usage: /wm set item_data <item_id|cmd> <value|NULL>", NamedTextColor.RED));
                                    }
                                }
                                else {
                                    CommandExecutor.sendMessage(Component.text("Usage: /wm set item_data <item_id|cmd> <value|NULL>", NamedTextColor.RED));
                                }
                            }
                            else {
                                CommandExecutor.sendMessage(Component.text("Invalid subcommand: " + args[1], NamedTextColor.RED));
                                CommandExecutor.sendMessage(Component.text("Usage: /wm set <npc_data|item_data> <field> <value|NULL>", NamedTextColor.RED));
                            }
                        }
                        else {
                            CommandExecutor.sendMessage(Component.text("Usage: /wm set <npc_data|item_data> <field> <value|NULL>", NamedTextColor.RED));
                        }
                    }
                    else {
                        CommandExecutor.sendMessage(Component.text("Invalid subcommand: " + args[0], NamedTextColor.RED));
                        CommandExecutor.sendMessage(Component.text("Usage: /wm <spawn|give|recipe|get|set>", NamedTextColor.RED));
                    }
                }
                else {
                    CommandExecutor.sendMessage(Component.text("Usage: /wm <spawn|give|recipe|get|set>", NamedTextColor.RED));
                }
            }
            else {
                CommandExecutor.sendMessage(NoPermissionMessage);
            }
        }
        else {
            sender.sendMessage("This command can only be executed by a player");
        }
        return true;
    }
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            return List.of("spawn", "give", "recipe", "get", "set");
        }
        else if (args.length == 2) {
            if (args[0].equals("spawn")) {
                return MerchantIds;
            }
            else if (args[0].equals("give") || args[0].equals("recipe")) {
                return ItemIds;
            }
            else if (args[0].equals("get")) {
                return List.of("general_config", "worlds_config", "merchants_config", "events_config", "npc_data", "item_data");
            }
            else if (args[0].equals("set")) {
                return List.of("npc_data", "item_data");
            }
        }
        else if (args.length == 3) {
            if (args[0].equals("spawn") || args[0].equals("give") || args[0].equals("recipe")) {
                return null;
            }
            else if (args[0].equals("get") && args[1].equals("worlds_config")) {
                return WorldNames;
            }
            else if (args[0].equals("get") && args[1].equals("merchants_config")) {
                return MerchantIds;
            }
            else if (args[0].equals("get") && args[1].equals("events_config")) {
                return List.of("on_spawn", "on_despawn", "on_death", "on_click", "on_claim", "on_heal", "on_item_craft", "on_follow_start", "on_follow_stop");
            }
            else if (args[0].equals("set") && args[1].equals("item_data")) {
                return List.of("item_id", "cmd");
            }
        }
        else if (args.length == 4) {
            if (args[0].equals("get") && args[1].equals("merchants_config")) {
                return List.of(
                    "name", "skin_value", "skin_signature", "spawn_text", "glow", "spawn_radius", "despawn_time", "claim_type", "items", "claim_cost",
                    "unclaimed.lost_distance",
                    "unclaimed.interaction_dialogue", "unclaimed.item_claim_dialogue", "unclaimed.incorrect_item_dialogue", "unclaimed.money_claim_dialogue", "unclaimed.insufficient_money_dialogue", "unclaimed.follow_dialogue", "unclaimed.unfollow_dialogue", "unclaimed.stuck_dialogue", "unclaimed.lost_dialogue", "unclaimed.heal_dialogue", "unclaimed.incorrect_food_item_dialogue", "unclaimed.full_health_dialogue", "unclaimed.incorrect_food_item_when_full_health_dialogue",
                    "unclaimed.shop",
                    "unclaimed.interaction_icon", "unclaimed.shop_icon", "unclaimed.sellgui_icon",
                    "unclaimed.item_icon", "unclaimed.money_icon",
                    "unclaimed.follow_icon", "unclaimed.already_following_icon", "unclaimed.unfollow_icon",
                    "unclaimed.interaction_menu",
                    "claimed.lost_distance",
                    "claimed.interaction_dialogue", "claimed.follow_dialogue", "claimed.unfollow_dialogue", "claimed.stuck_dialogue", "claimed.lost_dialogue", "claimed.heal_dialogue", "claimed.incorrect_food_item_dialogue", "claimed.full_health_dialogue", "claimed.incorrect_food_item_when_full_health_dialogue",
                    "claimed.shop",
                    "claimed.interaction_icon", "claimed.shop_icon", "claimed.sellgui_icon",
                    "claimed.follow_icon", "claimed.already_following_icon", "claimed.unfollow_icon",
                    "claimed.interaction_menu"
                );
            }
            else if (args[0].equals("set") && args[1].equals("npc_data")) {
                return List.of("merchant_id", "merchant_variant", "merchant_viewers", "creation_time", "following");
            }
            else if (args[0].equals("set") && args[1].equals("item_data") && (args[2].equals("item_id") || args[2].equals("cmd"))) {
                return List.of("NULL");
            }
        }
        else if (args.length == 5) {
            if (args[0].equals("set") && args[1].equals("npc_data") && (args[3].equals("merchant_id") || args[3].equals("merchant_viewers") || args[3].equals("creation_time"))) {
                return List.of("NULL");
            }
            else if (args[0].equals("set") && args[1].equals("npc_data") && args[3].equals("merchant_variant")) {
                return List.of("NULL", "unclaimed", "unclaimed_moving", "claimed", "claimed_moving");
            }
            else if (args[0].equals("set") && args[1].equals("npc_data") && args[3].equals("following")) {
                List<String> options = new ArrayList<>();
                options.add("NULL");
                for (Player player : Bukkit.getOnlinePlayers()) {
                    options.add(player.getName());
                }
                return options;
            }
        }
        return List.of();
    }
}