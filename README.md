![WanderingMerchants](https://raw.githubusercontent.com/MahinBro001238/WanderingMerchants/main/Banner.png)

## **Brief Overview**
Wandering Merchants brings RPG-style merchants to your server. Instead of every shop being confined to a fixed location, merchants spawn and roam the world on their own. Stumbling across one in the wild makes the server feel more alive. When a player finds a merchant, they can claim it by giving it one of its requested items or paying the configured amount of in-game currency. Once claimed, the merchant allows the player to interact with it to browse and buy items.

## **Compatibility**
The latest version of the plugin was built for Minecraft versions between 1.21.9 and 26.3 running on Paper. It may or may not work on other server software. It should work on forks of Paper such as Purpur and Pufferfish, though it has not been tested on them.

## **Required Plugins**
- EconomyShopGUI: https://modrinth.com/plugin/economyshopgui
  - EconomyShopGUI also requires an economy plugin to function properly.
- Citizens2: Not all Citizens2 builds support 1.21.9 to 26.3, so you must choose a specific build based on your Minecraft server's version:
  - 26.3, 26.2, 26.1.2, 26.1.1: https://ci.citizensnpcs.co/job/citizens2/ (latest)
  - 1.21.11: https://ci.citizensnpcs.co/job/Citizens2/4250
  - 1.21.10, 1.21.9: https://ci.citizensnpcs.co/job/Citizens2/4202

## **Setup Guide**

In EconomyShopGUI's config file, set the `direct-shop-command-console` (line 1350) field in the `disable-back` section to `true`. Otherwise, a player could open a merchant's shop and use the back button to access the main menu and other shops that the merchant was not supposed to provide access to. Set the `sellall` (line 1310), `shop` (line 1313), and `sellgui` (line 1322) fields in the `commands` section in EconomyShopGUI's config file to `false`. Otherwise, players could simply use commands to buy or sell items without visiting a merchant. If you want more control, such as you want to allow those commands to be available to certain players or in certain worlds, it is recommended that you look through their config file more thoroughly for your desired feature or use a permission manager plugin. Whatever method you choose, make sure players cannot just simply buy or sell items without visiting a merchant.

The line numbers provided assume that EconomyShopGUI's config version is 2.0.1.9 (which as of writing this is the latest). If the line numbers do not match, the fields should still be near those lines, If you still cannot find this, please look through the whole config


## **Under The Hood**
The NPCs themselves are created and controlled through Citizens2. For the actual trading functionality of buying and selling, instead of reinventing a new shop system, the merchants use EconomyShopGUI, which directly plugs into your server's economy. This means transactions with merchants use your existing in-game currency, and shop-related configuration can be done through EconomyShopGUI's config. Unclaimed merchants despawn after the amount of time configured for them.

## **Commands**

- `/wm spawn <merchant id> [player]` — Spawn a merchant at your location or at another player's location
  - `/wm spawn sylphie` or `/wm spawn sylphie MahinBro`

- `/wm give <item id> [player]` — Give a merchant item to yourself or another player
  - `/wm give sylphies_grimoire` or `/wm give sylphies_grimoire MahinBro`

- `/wm recipe <item id> [player]` — Open a merchant item's crafting recipe GUI for yourself or another player
  - `/wm recipe sylphies_grimoire` or `/wm recipe sylphies_grimoire MahinBro`

- `/wm get general_config` — View the general configuration settings

- `/wm get worlds_config <world name>` — View the configuration data for a specific world
  - `/wm get worlds_config world`

- `/wm get item_config <item id>` — View the configuration data for a specific item
  - `/wm get item_config sylphies_grimoire`

- `/wm get merchants_config <merchant id> <field>` — View a specific field from a merchant's configuration
  - `/wm get merchants_config sylphie claim_type`
  - `/wm get merchants_config sylphie unclaimed.interaction_menu`

- `/wm get events_config [event]` — View the configured commands for all events, or for one specific event
  - `/wm get events_config` or `/wm get events_config on_claim`

- `/wm get npc_data <npc id>` — View the internal data of a merchant NPC set by this plugin
  - `/wm get npc_data 3`

- `/wm get item_data` — View the internal data of the item in your main hand set by this plugin

- `/wm set npc_data <npc id> <field> <value|player|NULL>` — Set the internal data in NPCs used by this plugin

  > ⚠️ **Use with caution.** Incorrectly modifying internal data of a merchant NPC can lead to unexpected issues. Only use this command if you know what you are doing.

  | Fields | Description | Accepted Values | Example |
  |---|---|---|---|
  | `merchant_id` | The ID of a merchant defined in the config | A merchant ID, or `NULL` | `/wm set npc_data 3 merchant_id sylphie` |
  | `merchant_variant` | The current state of the merchant NPC | `unclaimed`, `unclaimed_moving`, `claimed`, `claimed_moving`, or `NULL` | `/wm set npc_data 3 merchant_variant claimed` |
  | `merchant_viewers` | The number of players currently viewing this NPC's GUI | An integer, or `NULL` | `/wm set npc_data 3 merchant_viewers 0` |
  | `creation_time` | The timestamp of when the merchant NPC was spawned | A long integer, or `NULL` | `/wm set npc_data 3 creation_time 1745000000000` |
  | `following` | The player this NPC is currently following | An online player's name, or `NULL` to stop following | `/wm set npc_data 3 following MahinBro` |

  Use `NULL` as the value to clear a field.

- `/wm set item_data item_id <value|NULL>` — Set or remove the merchant item ID on the item in your main hand
  - `/wm set item_data item_id sylphies_grimoire`

  > ⚠️ **Use with caution.** Setting an item ID on an unrelated item can cause it to be accepted by a merchant. Setting an incorrect item ID on an actual merchant item can cause it to not be accepted by the merchant. Only use this command if you know what you are doing.

- `/wm set item_data cmd <value|NULL>` — Set or remove the custom model data of the item in your main hand
  - `/wm set item_data cmd sylphies_grimoire`

  > ⚠️ **Use with caution.** Modifying the custom model data of an item may cause it to display a different texture. Only use this command if you know what you are doing.

## **Events**

You can configure commands to run when certain events occur. All commands are executed by the console after the event has completed. Set an event to `null` if you do not want any commands to run when it occurs; otherwise, add a list of commands under the event.

| Event | Description | Available Placeholders |
|---|---|---|
| `on_spawn` | When a merchant spawns into a world | `%npc_id%`, `%merchant_id%`, `%merchant_name%`, `%merchant_world%`, `%player%`, ... |
| `on_despawn` | When a merchant despawns due to its despawn timer | `%npc_id%`, `%merchant_id%`, `%merchant_name%`, `%merchant_variant%`, `%merchant_world%`, ... |
| `on_death` | When a merchant dies | `%npc_id%`, `%merchant_name%`, `%merchant_world%`, `%player%`, `%player_world%`, ... |
| `on_click` | When a player clicks on a merchant NPC | `%npc_id%`, `%merchant_name%`, `%merchant_variant%`, `%player%`, `%player_world%`, ... |
| `on_claim` | When a merchant is claimed | `%npc_id%`, `%merchant_name%`, `%player%`, `%claim_type%`, `%claim_value%`, ... |
| `on_heal` | When a player heals a merchant | `%npc_id%`, `%merchant_name%`, `%player%`, `%old_health%`, `%new_health%`, ... |
| `on_item_craft` | When a player crafts an item using a merchant's recipe | `%item_id%`, `%player%`, `%player_world%`, `%player_x%`, `%player_y%`, ... |
| `on_follow_start` | When a merchant begins following a player | `%npc_id%`, `%merchant_name%`, `%merchant_world%`, `%player%`, `%player_world%`, ... |
| `on_follow_stop` | When a merchant stops following a player | `%npc_id%`, `%merchant_name%`, `%player%`, `%player_world%`, `%unfollow_reason%`, ... |

Read the [default config](https://github.com/MahinBro001238/WanderingMerchants/blob/main/src/main/resources/config.yml) for more information.

## **Permissions**

| Permission | Description | Who has it by default |
|---|---|---|
| `wanderingmerchants.wm` | Allows the use of the /wm command | Operators only |

## **Multi-World Support**

You can configure multiple worlds in which merchants can spawn. You can customize which merchants can spawn in each world, how frequently they spawn, and how rare each merchant is relative to the others. Merchant spawning is supported in overworld worlds only; the Nether and the End are not supported for merchant spawning.

## **Feeding Mechanism**

You can heal a merchant by clicking the health icon in its interaction menu while holding a food item in your main hand. The available food items are:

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
