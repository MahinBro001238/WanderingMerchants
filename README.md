![WanderingMerchants](https://raw.githubusercontent.com/MahinBro001238/WanderingMerchants/main/Banner.png)

## **Brief Overview**
Wandering Merchants brings RPG-style merchants to your server. Instead of every shop being in a fixed location like being confined to a single market area, these merchants spawn and roam the world on their own, and stumbling across one out in the wild make the server feel more alive. When a player finds a merchant, the player must give it an item specific to its personality and in return the merchant will allow the player to interact with it to browse and buy items.

## **Minecraft Version And Server Software**
The latest version plugin was built for Minecraft versions between 26.3 and 1.21.9 running on Paper. It may or may not work on other server software. It should work on forks of Paper such as Purpur and Pufferfish, though it has not been tested on them.

## **Required Plugins**
- EconomyShopGUI: https://www.spigotmc.org/resources/economyshopgui.69927/
  - EconomyShopGUI also requires an economy plugin to function properly
- Citizens2: Not all Citizens2 builds support 26.3 to 1.21.9, you must choose a specific build based on your Minecraft server's version:
    - 26.3, 26.2, 26.1.2, 26.1.1: https://ci.citizensnpcs.co/job/citizens2/ (latest)
    - 1.21.11: https://ci.citizensnpcs.co/job/Citizens2/4250
    - 1.21.10, 1.21.9: https://ci.citizensnpcs.co/job/Citizens2/4202

## **Setup Guide**
- Make sure that players have the permissions 'economyshopgui.shop' and 'economyshopgui.sellgui.all' set to false. This makes it so that players can make transactions through the merchants only otherwise why would players even bother to go to a merchant to buy or sell items when they can just do so using commands like `/shop`.

- Make sure to set 'direct-shop-command-console' to 'true' in the EconomyShopGUI's config. This is because if a player were to open a shop, the player could just use the back button to go the main menu of the plugin and access all the other shops that the merchant was not supposed to give access to.

## **Under The Hood**
The NPCs themselves are created and controlled through Citizens2. For the actual trading functionality of buying and selling, instead of reinventing a new shop system, the merchants use EconomyShopGUI (which directly plugs into your server's economy) for their shops mean transactions with the merchants uses your existing in-game currency meaning all shop related configuration can be done through EconomyShopGUI's config. Merchants that have not been given their desired items will disappear after a certain amount of time.

## **Commands**

- `/wm spawn <merchant id> [player]` — Spawn a merchant at your location or at another player's location
  - `/wm spawn sylphie` or `/wm spawn sylphie MahinBro`

- `/wm give <merchant id> [player]` — Give a merchant's item to yourself or another player
  - `/wm give sylphie` or `/wm give sylphie MahinBro`

- `/wm recipe <merchant id> [player]` — Open a merchant item's crafting recipe GUI for yourself or another player
  - `/wm recipe sylphie` or `/wm recipe sylphie MahinBro`

- `/wm get general_config` — View the config data general settings

- `/wm get worlds_config <world name>` — View the config data for a specific world
  - `/wm get worlds_config world`

- `/wm get merchants_config <merchant id>` — View the config data of a merchant
  - `/wm get merchants_config sylphie`

- `/wm get npc_data <npc id>` — View the internal data of a merchant NPC set by this plugin
  - `/wm get npc_data 3`

- `/wm get item_data` — View the internal data of the item in your main hand set by this plugin

- `/wm set npc_data <npc id> <field> <value|player|NULL>` — Set the internal data in NPCs used by this plugin

  > ⚠️ **Use with caution.** Incorrectly modifying internal data of a merchant NPC can lead to unexpected issues. Only use this command if you know what you are doing.

  | Fields | Description | Accepted Values | Example |
  |---|---|---|---|
  | `merchant_id` | The ID of a merchant defined in the config | A merchant ID, or `NULL` | `/wm set npc_data 3 merchant_id sylphie` |
  | `merchant_variant` | The current state of the merchant NPC | `stray`, `stray_moving`, `shopkeeper`, `shopkeeper_moving`, or `NULL` | `/wm set npc_data 3 merchant_variant shopkeeper` |
  | `merchant_viewers` | The number of players currently viewing this NPC's GUI. Only for stray variants | An integer, or `NULL` | `/wm set npc_data 3 merchant_viewers 0` |
  | `creation_time` | The timestamp of when this NPC was spawned | A long integer, or `NULL` | `/wm set npc_data 3 creation_time 1745000000000` |
  | `following` | The player this NPC is currently following | An online player's name, or `NULL` to stop following | `/wm set npc_data 3 following MahinBro` |

  Use `NULL` as the value to clear the field.

- `/wm set item_data id <value|NULL>` — Set the merchant item ID for the item in your main hand
  - `/wm set item_data id sylphie_scroll`

  > ⚠️ **Use with caution.** Setting an item ID on even dirt can cause it to be accepted by a merchant, or setting an incorrect item ID on an actual merchant item can cause it to not be accepted by the merchant. Only use this command if you know what you are doing.

- `/wm set item_data cmd <value|NULL>` — Set the custom model data of the item in your main hand
  - `/wm set item_data cmd sylphie_grimoire`

  > ⚠️ **Use with caution.** Modifying the custom model data of an item may cause it to display a different texture. Only use this command if you know what you are doing.

## **Events**

You can configure commands to run when certain events occur. All commands are executed by the console after the event has completed. Set an event to `null` if you do not want any commands to run when it occurs other wise, add a list of commands under the event.

| Event | Description |
|---|---|
| `on_spawn` | When a merchant spawns into a world |
| `on_despawn` | When a merchant despawns due to its despawn timer |
| `on_kill` | When a merchant is killed |
| `on_click` | When a player clicks on a merchant NPC |
| `on_convert_to_shopkeeper` | When a non-shopkeeper merchant becomes a shopkeeper |
| `on_heal` | When a player heals a merchant |
| `on_item_craft` | When a player crafts an item using a merchant's recipe |
| `on_follow_start` | When a merchant begins following a player |
| `on_follow_stop` | When a merchant stops following a player |

### **Available Placeholders**

| Placeholder | Description |
|---|---|
| `%npc_id%` | The merchant NPC's Citizens ID |
| `%merchant_id%` | The merchant's ID |
| `%merchant_name%` | The merchant NPC's display name |
| `%merchant_variant%` | The merchant's current variant |
| `%merchant_shop%` | The merchant's shop name |
| `%merchant_x%`, `%merchant_y%`, `%merchant_z%` | The merchant's X, Y, and Z coordinates |
| `%player%` | The player associated with the event |
| `%player_x%`, `%player_y%`, `%player_z%` | The player's X, Y, and Z coordinates |
| `%world%` | The world name |
| `%old_health%` | The merchant's health before being healed (only for `on_heal`) |
| `%new_health%` | The merchant's health after being healed (only for `on_heal`) |

Read the default config file of the plugin for more information about the events and their placeholders.

## **Permissions**

| Permission | Description | Who has it by default |
|---|---|---|
| `wanderingmerchants.wm` | Allows the use of /wm command | Operators only |

## **Multi-World Support**

You can have multiple worlds in which merchants can spawn in. You can customize which merchants can spawn in which worlds and how frequently should merchants spawn in a world. You can also customize how rarely a merchant can spawn in a world. Nether and the end are not supproted, only overworld worlds are supported. Read the default config file of the plugin for more information.

## **Feeding Mechanism**

You can heal a merchant. To do so, click the health icon in its GUI while holding a food item in your main hand. THe available food items are:

| Food | Health Restored |
|---|---:|
| Cooked Beef | 4 |
| Cooked Porkchop | 4 |
| Cooked Mutton | 3 |
| Cooked Chicken | 3 |

## **Optional Plugins**
- LuckPerms: https://modrinth.com/plugin/luckperms (you can use any permission manager plugin you like)
- Vault 2.0: https://modrinth.com/plugin/vault-2.0-economy-plugins (you can use any economy plugin you like)

## **Support**
For support or questions, join my discord server: https://discord.gg/8yrbGUCFFD

## **License**
Licensed under the Apache License 2.0

## **Other Projects**
Check out other cool stuff I made at https://modrinth.com/user/MahinBro001238

## **Side Note**

The world seed used in the gameplay images is 3353863628485365188 in version 26.3 if anyone cares 😄.
