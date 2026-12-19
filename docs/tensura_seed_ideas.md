# Tensura Agriculture — crop roster & seed ideas

53 crops registered (30 resource + 23 mob). Tier = Mystical Agriculture crop tier
(1 Inferium … 5 Supremium, 6 Magicium). "Done" = crop + essence recipe(s) +
conditions shipped. Ideas below the roster are not yet implemented.

## Resource crops (30)

| Tier | Crop | Seed material |
|---|---|---|
| 1 | monster_leather_d | tensura:monster_leather_d |
| 2 | magic_ore, low_magic_crystal, beast_horn, copper_shell, monster_leather_c | tensura shards/materials |
| 3 | low_magisteel, slime_core, medium_magic_crystal, earth/fire/water/wind_elemental, monster_leather_b | tensura ingots/shards |
| 4 | high_magisteel, mithril, high_magic_crystal, space_elemental, dragon_knuckle, marionette_heart, elemental_essence, monster_leather_a | tensura ingots |
| 5 | zane_blood | tensura:zane_blood |
| 6 | pure_magisteel, orichalcum, adamantite, hihiirokane, monster_leather_special_a, life*, skill* | tensura ingots / bottles / tomes |

\* `life` and `skill` are disabled by default for new installs.

## Mob crops (23)

| Tier | Crop | Soul source |
|---|---|---|
| 2 | giant_ant, insectar, black_spider, evil_centipede, giant_bat, tempest_serpent | soul jars (12/jar) |
| 3 | knight_spider, unicorn, hell_moth, armorsaurus, blade_tiger, sissie, spear_toro, one_eyed_owl, dragon_peacock | soul jars (20/jar) |
| 4 | lizardman, orc, pegacorn*, basilisk* | soul jars (20–35/jar) |
| 5 | moonlight*, ruhk* | soul jars (1/jar — boss cost) |
| 6 | charybdis, daemon | soul jars (1 / 60 per jar) |

\* kill-only for now: no soul-extraction recipe; essence comes from the mob drop itself.

## Phase E ideas (not yet implemented)

- [ ] Magic Stone (T3) — `tensura:magic_stone`
- [ ] Hipokute Grass (T1) — `tensura:hipokute_grass` (+ Low/High/Full potion logic)
- [ ] Coins: bronze, silver, gold, stellar gold — 100:1 conversion chain
- [ ] Daemon Core (T6) — 8 Daemon Essence + Magic Stone → `tensura:daemon_core`
- [ ] Element cores — `element_core_empty`, `element_core_{earth,fire,water,wind,space}`
- [ ] Mob crops: Megalodon, Cattledeer (verify entity IDs + soul types)
- [ ] Later: Elemental Colossus, greater spirits, slime evolutions, Orc Lord,
      Direwolf line, Revival Elixir, reset scrolls (disabled by default)
- [ ] Dropped: `tempest_coin`, `holy_armaments_helmet`

Every new crop needs: seed, essence + flower textures, lang entries, a `crop:`
condition, and a soul-extraction route or an explicit kill-only entry in
`tools/validate_recipes.py`.
