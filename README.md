# ProductiveBeesJS (`productivebees_js`)

面向 **Minecraft 1.21.1 NeoForge** 的 **Productive Bees（资源蜜蜂）** 全功能 KubeJS 7 附属模组，覆盖全部 10 大本体配方 Schema、真正可运行的自定义孵化器配方、声明式新增/修改/禁用蜜蜂（补全被动药水光环与自动翻译）、15 个脚本事件钩子、自定义蜂蜜发电机燃料、方块破坏生成蜜蜂、额外花朵规则、基因与蜜蜂物品全局工具、热重载静态缓存修复与可选 JEI 展示。

## 核心特性一览

1. **11 大配方 Schema（`ServerEvents.recipes`）**
   - 本体全部 10 类配方：`centrifuge`、`advanced_beehive`、`bee_breeding`、`bee_conversion`、`bee_spawning`、`bee_fishing`、`block_conversion`、`item_conversion`、`bottler`、`bee_nbt_changer`；
   - **真正可运行的自定义孵化器配方**：`event.recipes.productivebees.incubation(...)`（底层落盘 `productivebees_js:incubation`，支持 `inputCount` / `catalystCount` / `processingTime` / `energy` 并在 JEI 原生孵化器分类中展示）；
   - 智能组件原料与概率区间产出简写：支持 `'comb:diamond'`、`'comb_block:diamond'`、`'1-3x #c:gems/diamond @ 25%'`、`{ item, min, max, chance }`，自动保留 `productivebees:bee_type` 组件。
2. **声明式蜜蜂定义、修改与禁用（`registerBees` / `serverBees`）**
   - 纯链式新增可配置蜜蜂，自动规范化到 `productivebees:<name>`，自动生成多语言名称与 JEI 描述，并支持一键生成默认蜂箱产出与离心配方；
   - **突破本体子目录限制**：直接按 ID 增量修改任意子目录下的本体蜜蜂（只覆写改动的字段）或彻底禁用（联动令 `productivebees:bee_exists` 返回 `false`，自动关闭关联配方）；
   - **补全本体未实现的 `passiveEffects`**：支持 `.passiveEffect('minecraft:regeneration', 200)` 让自定义蜜蜂拥有真实被动药水光环。
3. **热重载机制扩展与可选 JEI 展示**
   - `ProductiveBeesEvents.registerGeneratorFuels`：为蜂蜜发电机注册自定义流体燃料（自定义 FE/t 与 mB/t）与物品转液体规则；
   - `ProductiveBeesEvents.registerBlockBreakSpawns`：破坏任意方块/`#标签`（支持方块状态属性条件）生成指定蜜蜂，并可关闭本体可可豆/幽暗瓜内置生成；
   - `ProductiveBeesEvents.registerCustomFlowers`：为任意蜜蜂（含特种蜂与 `*` 通配）声明式追加额外合法花朵方块、物品、流体或生物。
4. **10 大运行时钩子（无监听器时零额外性能开销）**
   - 桥接 ProductiveLib 原生事件：`beePollination`、`beeRelease`、`validUpgrades`、`entityFilter`；
   - Mixin 扩展高频钩子：`hiveProduce`、`centrifugeComplete`、`beeConversion`、`beeBreeding`（覆盖自然交配、蜂箱幼蜂升级与繁殖室）、`geneExtract`（覆盖装瓶机压榨、离心机提基因瓶与蜂箱基因采样）、`flowerCheck`。
5. **全局工具对象 `ProductiveBees.*` 与热重载缓存修复**
   - 快捷构造蜜脾、蜜脾块、组件原料、刷怪蛋、基因、蜂蜜零食、普通/坚固蜂笼；读写蜜蜂实体 5 维基因、在世界中生成指定基因蜜蜂；
   - 服务端重载自动清理本体 6 处未清空的静态配方缓存与 `BEE_CONDITIONS`，确保 `/reload` 实时生效。

---

## 1. 启动期声明新蜜蜂与修改本体蜜蜂（`kubejs/startup_scripts/productive_bees.js`）

> 在 `startup_scripts` 注册的自定义蜜蜂会自动同步双端、生成多语言翻译、进入创造模式标签页与初始 JEI。

```js
ProductiveBeesEvents.registerBees(event => {
  // 1) 注册一只全新自定义蜜蜂，并一键附带蜂箱产出与离心配方
  event.create('mythril', bee => {
    bee.colors('#4fd1e8', '#1d3c4e', '#8af3ff')
      .particleColor('#4fd1e8')
      .particleType('rising')
      .renderer('default_crystal')
      .flowerTag('c:storage_blocks/diamond')
      .size(0.85)
      .speed(1.2)
      .fireproof(true)
      .stingless(true)
      .productivity('high')
      .endurance('strong')
      .behavior('metaturnal')
      .weatherTolerance('any')
      .passiveEffect('minecraft:haste', 200)
      .group('Custom')
      .displayName('en_us', 'Mythril Bee')
      .displayName('zh_cn', '秘银蜂')
      .description('zh_cn', '采集高纯度魔力晶体并产出秘银蜜脾。')
      .withDefaultHiveProduce(0.05)
      .withCentrifugeOutput('minecraft:diamond', 1, 2, 0.35)
      .withCentrifugeOutput('productivebees:wax', 1, 1, 1.0)
      .withCentrifugeFluid('productivebees:honey', 150)
      .withCentrifugeTime(200)
  })

  // 2) 增量修改本体钻石蜂（无需猜测其所在的 gems/ 子目录）
  event.modify('diamond', bee => {
    bee.weatherTolerance('rain')
      .passiveEffect('minecraft:night_vision', 240)
  })

  // 3) 彻底禁用某只本体蜜蜂（同步关闭其 bee_exists 条件配方）
  // event.disable('draconic')
})
```

---

## 2. 服务端配方与热重载规则（`kubejs/server_scripts/productive_bees.js`）

```js
// 1) 11 大配方 Schema 演示
ServerEvents.recipes(event => {
  // 离心机：支持 'comb:<bee>' 简写与 'min-max x item @ chance%' 概率区间简写
  event.recipes.productivebees.centrifuge(
    ['1-2x #c:gems/emerald @ 40%', 'productivebees:wax'],
    'comb:diamond',
    Fluid.of('productivebees:honey', 120),
    160
  )

  // 高级蜂箱产出
  event.recipes.productivebees.advanced_beehive(
    ['comb:mythril', 'minecraft:amethyst_shard @ 15%'],
    'mythril'
  )

  // 蜜蜂繁殖与右键物品转化
  event.recipes.productivebees.bee_breeding('mythril', 'diamond', 'ender', 0.05)
  event.recipes.productivebees.bee_conversion('mythril', 'diamond', 'minecraft:echo_shard', 0.8)

  // 独居巢诱捕与钓鱼钓蜂
  event.recipes.productivebees.bee_spawning(['mythril'], 'productivebees:end_stone_nest', '#c:is_end', 'minecraft:chorus_fruit')
  event.recipes.productivebees.bee_fishing('mythril', ['minecraft:deep_ocean', 'minecraft:warm_ocean'], 0.05)

  // 方块转化、喂食槽物品转化、装瓶机、NBT 修改
  event.recipes.productivebees.block_conversion(['mythril'], 'minecraft:amethyst_block', 'minecraft:budding_amethyst', 0.25)
  event.recipes.productivebees.item_conversion('minecraft:heart_of_the_sea', ['mythril'], 'minecraft:nautilus_shell', 0.2)
  event.recipes.productivebees.bottler('minecraft:experience_bottle', Fluid.of('productivebees:honey', 250), 'minecraft:glass_bottle')

  // 真正可运行的自定义孵化器配方（支持 inputCount、catalystCount、processingTime、energy）
  event.recipes.productivebees.incubation(
    ProductiveBees.spawnEgg('mythril'),
    'minecraft:egg',
    'minecraft:echo_shard',
    240
  ).inputCount(1).catalystCount(2).energy(40)
})

// 2) 蜂蜜发电机自定义流体燃料与物品转液体
ProductiveBeesEvents.registerGeneratorFuels(event => {
  event.addFluid('minecraft:lava', 120, 4)
  event.addItem('minecraft:sugar', 'productivebees:honey', 100)
})

// 3) 破坏方块概率生成蜜蜂（支持方块状态属性条件与 JEI 展示）
ProductiveBeesEvents.registerBlockBreakSpawns(event => {
  event.add('mypack:amethyst_cluster_mythril', 'minecraft:amethyst_cluster', 'mythril')
    .chance(0.15)
    .count(1, 2)
    .angry(false)
    .requireNoSilkTouch(true)
})

// 4) 为任意蜜蜂声明式追加额外合法花朵
ProductiveBeesEvents.registerCustomFlowers(event => {
  event.addBlock('mythril', 'minecraft:budding_amethyst')
  event.addBlock('productivebees:quarry_bee', 'minecraft:deepslate')
})

// 5) 运行时热重载钩子（蜂箱产出、离心机、基因提取、采蜜、繁殖等）
ProductiveBeesEvents.hiveProduce(event => {
  if (event.beeId == 'productivebees:mythril' && event.dimension == 'minecraft:the_end') {
    event.addOutput('minecraft:ender_pearl')
  }
})

ProductiveBeesEvents.beePollination(event => {
  if (event.beeId == 'productivebees:mythril' && event.flowerBlock) {
    // 自定义采蜜后逻辑
  }
})

ProductiveBeesEvents.validUpgrades(event => {
  if (event.blockId == 'productivebees:incubator') {
    event.add('productivelib:upgrade_productivity')
  }
})
```
