// ProductiveBeesJS ProbeJS 静态类型声明：提供 ProductiveBeesEvents、全局 ProductiveBees 工具对象及字面量枚举补全。

type ProductiveBeeRendererType =
    | 'default'
    | 'default_crystal'
    | 'default_shell'
    | 'default_foliage'
    | 'elvis'
    | 'small'
    | 'slim'
    | 'tiny'
    | 'thicc'
    | 'translucent_with_center';

type ProductiveBeeParticleType = 'drip' | 'pop' | 'lava' | 'portal' | 'rising';
type ProductiveBeeRenderTransform = 'none' | 'flipped';
type ProductiveBeeAttackResponse = 'fire' | 'lava';
type ProductiveBeePostPollination = 'amber_encase' | 'bonemeal' | 'force_grow_crop' | 'sus';

type ProductiveBeeGeneAttribute =
    | 'type'
    | 'productivity'
    | 'endurance'
    | 'temper'
    | 'behavior'
    | 'weather_tolerance';

type ProductiveBeeProductivityValue = 'normal' | 'medium' | 'high' | 'very_high' | 'productivity.normal' | 'productivity.medium' | 'productivity.high' | 'productivity.very_high';
type ProductiveBeeEnduranceValue = 'weak' | 'normal' | 'medium' | 'strong' | 'endurance.weak' | 'endurance.normal' | 'endurance.medium' | 'endurance.strong';
type ProductiveBeeTemperValue = 'passive' | 'normal' | 'aggressive' | 'hostile' | 'temper.passive' | 'temper.normal' | 'temper.aggressive' | 'temper.hostile';
type ProductiveBeeBehaviorValue = 'diurnal' | 'nocturnal' | 'metaturnal' | 'behavior.diurnal' | 'behavior.nocturnal' | 'behavior.metaturnal';
type ProductiveBeeWeatherValue = 'none' | 'rain' | 'any' | 'weather_tolerance.none' | 'weather_tolerance.rain' | 'weather_tolerance.any';

type ProductiveBeeChancedOutputInput =
    | string
    | any
    | {
        item: string | any;
        min?: number;
        max?: number;
        count?: number;
        chance?: number | string;
    };

declare namespace ProductiveBeesEvents {
    // startup_scripts：注册新可配置蜜蜂、增量修改或禁用已有蜜蜂（自动生成翻译并进入创造标签页）
    function registerBees(handler: (event: ProductiveBeesRegisterEvent) => void): void;

    // server_scripts：服务端热重载新增、增量修改或禁用可配置蜜蜂
    function serverBees(handler: (event: ProductiveBeesRegisterEvent) => void): void;

    // server_scripts：注册蜂蜜发电机自定义流体燃料与物品转液体规则（支持 /reload 与 JEI）
    function registerGeneratorFuels(handler: (event: ProductiveBeesGeneratorFuelsEvent) => void): void;

    // server_scripts：注册破坏方块生成蜜蜂规则（支持 /reload 与 JEI）
    function registerBlockBreakSpawns(handler: (event: ProductiveBeesBlockBreakSpawnsEvent) => void): void;

    // server_scripts：为任意蜜蜂声明式追加额外合法花朵方块、物品、流体或生物
    function registerCustomFlowers(handler: (event: ProductiveBeesCustomFlowersEvent) => void): void;

    // server_scripts：蜜蜂采蜜完成钩子（桥接 BeePollinationCompleteEvent）
    function beePollination(handler: (event: ProductiveBeesPollinationEvent) => void): void;

    // server_scripts：蜜蜂从蜂箱/独居巢释放钩子（桥接 BeeReleaseEvent）
    function beeRelease(handler: (event: ProductiveBeesReleaseEvent) => void): void;

    // server_scripts：机器/蜂箱有效升级卡校验钩子（桥接 CollectValidUpgradesEvent）
    function validUpgrades(handler: (event: ProductiveBeesValidUpgradesEvent) => void): void;

    // server_scripts：实体过滤升级卡右键生物录入钩子（桥接 AddEntityToFilterEvent）
    function entityFilter(handler: (event: ProductiveBeesEntityFilterEvent) => void): void;

    // server_scripts：高级蜂箱结算蜜蜂产出钩子（可增删改产出列表或 cancel）
    function hiveProduce(handler: (event: ProductiveBeesHiveProduceEvent) => void): void;

    // server_scripts：离心机/电动离心机/加热离心机配方结算钩子（可改写物品与流体产出或 cancel）
    function centrifugeComplete(handler: (event: ProductiveBeesCentrifugeCompleteEvent) => void): void;

    // server_scripts：玩家手持物品右键蜜蜂转化钩子（可改写目标蜜蜂或 cancel）
    function beeConversion(handler: (event: ProductiveBeesConversionEvent) => void): void;

    // server_scripts：蜜蜂自然交配/蜂箱幼蜂升级/繁殖室繁殖后代钩子（可改写子代或 cancel）
    function beeBreeding(handler: (event: ProductiveBeesBreedingEvent) => void): void;

    // server_scripts：基因提取钩子（bottler_squash / centrifuge_bottle / hive_sampler）
    function geneExtract(handler: (event: ProductiveBeesGeneExtractEvent) => void): void;

    // server_scripts：蜜蜂检查花朵合法性动态判定钩子（可 allow() / deny()）
    function flowerCheck(handler: (event: ProductiveBeesFlowerCheckEvent) => void): void;
}

interface ProductiveBeeDefinitionBuilder {
    primaryColor(color: string | number): this;
    secondaryColor(color: string | number): this;
    tertiaryColor(color: string | number): this;
    colors(primary: string | number, secondary: string | number, tertiary: string | number): this;
    particleColor(color: string | number): this;
    particleType(type: ProductiveBeeParticleType | string): this;
    colorCycle(enabled: boolean): this;
    beeTexture(texturePath: string): this;
    renderer(renderer: ProductiveBeeRendererType | string): this;
    renderTransform(transform: ProductiveBeeRenderTransform | string): this;
    translucent(enabled: boolean): this;
    useGlowLayer(enabled: boolean): this;
    model(model: string): this;
    animation(animation: string): this;
    flowerTag(tag: string): this;
    flowerBlock(blockId: string): this;
    flowerItem(itemId: string): this;
    flowerFluid(fluidOrTag: string): this;
    flowerEntityTag(entityTag: string): this;
    flowerType(flowerType: 'blocks' | 'entity_types' | string): this;
    nestingPreference(blockTag: string): this;
    size(size: number): this;
    pollinatedSize(size: number): this;
    speed(speed: number): this;
    attack(damage: number): this;
    breedingItem(itemOrTag: string, count?: number): this;
    selfbreed(enabled: boolean): this;
    createComb(enabled: boolean): this;
    attackResponse(response: ProductiveBeeAttackResponse | string): this;
    postPollination(action: ProductiveBeePostPollination | string): this;
    fireproof(enabled: boolean): this;
    withered(enabled: boolean): this;
    blinding(enabled: boolean): this;
    draconic(enabled: boolean): this;
    slimy(enabled: boolean): this;
    teleporting(enabled: boolean): this;
    munchies(enabled: boolean): this;
    redstoned(enabled: boolean): this;
    stringy(enabled: boolean): this;
    stingless(enabled: boolean): this;
    waterproof(enabled: boolean): this;
    coldResistant(enabled: boolean): this;
    selfheal(enabled: boolean): this;
    irradiated(enabled: boolean): this;
    invulnerableTo(...damageMsgIds: string[]): this;
    attribute(attribute: Exclude<ProductiveBeeGeneAttribute, 'type'>, value: string): this;
    productivity(level: ProductiveBeeProductivityValue): this;
    endurance(level: ProductiveBeeEnduranceValue): this;
    temper(level: ProductiveBeeTemperValue): this;
    behavior(level: ProductiveBeeBehaviorValue): this;
    weatherTolerance(level: ProductiveBeeWeatherValue): this;
    passiveEffect(effectId: string, durationTicks: number): this;
    group(group: string): this;
    displayName(englishName: string): this;
    displayName(langCode: string, text: string): this;
    description(englishDesc: string): this;
    description(langCode: string, text: string): this;
    descriptionKey(langKey: string): this;
    withDefaultHiveProduce(pollenChance?: number): this;
    withCentrifugeOutput(itemOrTag: string, chance?: number): this;
    withCentrifugeOutput(itemOrTag: string, min: number, max: number, chance: number): this;
    withCentrifugeFluid(fluidOrTag: string, amount: number): this;
    withCentrifugeTime(ticks: number): this;
    rawProperty(key: string, value: any): this;
}

interface ProductiveBeesRegisterEvent {
    create(beeId: string, config: (builder: ProductiveBeeDefinitionBuilder) => void): void;
    bee(beeId: string, config: (builder: ProductiveBeeDefinitionBuilder) => void): void;
    modify(beeId: string, config: (builder: ProductiveBeeDefinitionBuilder) => void): void;
    disable(...beeIds: string[]): void;
    remove(...beeIds: string[]): void;
}

interface ProductiveBeesGeneratorFuelsEvent {
    addFluid(fluidOrTag: string, energyPerTick: number, fluidPerTick?: number): void;
    addItem(itemOrTag: string, fluidId: string, fluidAmount: number, remainderItemId?: string): void;
    disableDefaultHoney(disable: boolean): void;
    disableDefaultItems(disable: boolean): void;
}

interface ProductiveBeeBlockBreakSpawnBuilder {
    blockProperty(propertyName: string, expectedValue: string): this;
    count(count: number): this;
    count(min: number, max: number): this;
    chance(chance: number): this;
    angry(angry: boolean): this;
    ignoreCreative(ignoreCreative: boolean): this;
    requireNoSilkTouch(requireNoSilkTouch: boolean): this;
}

interface ProductiveBeesBlockBreakSpawnsEvent {
    add(ruleId: string, blockOrTag: string, beeId: string): ProductiveBeeBlockBreakSpawnBuilder;
    disableDefaultSugarbag(disable: boolean): void;
    disableDefaultUtheric(disable: boolean): void;
}

interface ProductiveBeesCustomFlowersEvent {
    addBlock(beeId: string, blockOrTag: string): void;
    addItem(beeId: string, itemOrTag: string): void;
    addFluid(beeId: string, fluidOrTag: string): void;
    addEntity(beeId: string, entityOrTag: string): void;
}

interface ProductiveBeesPollinationEvent {
    readonly level: any;
    readonly dimension: string;
    readonly bee: any;
    readonly beeId: string;
    readonly flowerPos: any;
    readonly flowerState: any;
    readonly flowerBlock: any;
    cancel(): void;
}

interface ProductiveBeesReleaseEvent {
    readonly level: any;
    readonly dimension: string;
    readonly bee: any;
    readonly beeId: string;
    readonly hiveBlockEntity: any;
    readonly pos: any;
    readonly state: any;
    readonly block: any;
    readonly releaseStatus: string;
    readonly honeyDelivered: boolean;
    readonly simulated: boolean;
    cancel(): void;
}

interface ProductiveBeesValidUpgradesEvent {
    readonly blockEntity: any;
    readonly blockId: string;
    readonly blockEntityTypeId: string;
    readonly validUpgradeIds: string[];
    add(itemId: string): void;
    remove(itemId: string): void;
    clear(): void;
}

interface ProductiveBeesEntityFilterEvent {
    readonly level: any;
    readonly entity: any;
    readonly entityId: string;
    key: string;
    setKey(newKey: string): void;
    cancel(): void;
}

interface ProductiveBeesHiveProduceEvent {
    readonly level: any;
    readonly dimension: string;
    readonly hive: any;
    readonly pos: any;
    readonly state: any;
    readonly block: any;
    readonly bee: any;
    readonly beeId: string;
    readonly combBlockUpgrade: boolean;
    readonly simulated: boolean;
    readonly upgradeModifier: number;
    readonly outputs: any[];
    addOutput(stack: any): void;
    clearOutputs(): void;
    setOutputs(newOutputs: any[]): void;
    cancel(): void;
}

interface ProductiveBeesCentrifugeCompleteEvent {
    readonly level: any;
    readonly centrifuge: any;
    readonly pos: any;
    readonly block: any;
    readonly heated: boolean;
    readonly powered: boolean;
    readonly recipeId: any;
    readonly input: any;
    readonly batchMultiplier: number;
    readonly stripWax: boolean;
    readonly itemOutputs: any[];
    fluidOutput: any;
    addItemOutput(stack: any): void;
    clearItemOutputs(): void;
    setItemOutputs(stacks: any[]): void;
    setFluidOutput(fluid: any): void;
    cancel(): void;
}

interface ProductiveBeesConversionEvent {
    readonly level: any;
    readonly player: any;
    readonly sourceBee: any;
    readonly sourceBeeId: string;
    readonly item: any;
    resultBeeId: string | null;
    consumeItem: boolean;
    setResultBeeId(beeId: string | null): void;
    setConsumeItem(consumeItem: boolean): void;
    cancel(): void;
}

interface ProductiveBeesBreedingEvent {
    readonly level: any;
    readonly parent1: any;
    readonly parent2: any;
    readonly parent1Id: string;
    readonly parent2Id: string;
    readonly offspringBeeId: string | null;
    readonly defaultOffspring: any;
    setOffspringBeeId(beeId: string | null): void;
    cancel(): void;
}

interface ProductiveBeesGeneExtractEvent {
    readonly level: any;
    readonly pos: any;
    readonly source: 'bottler_squash' | 'centrifuge_bottle' | 'hive_sampler';
    readonly bee: any;
    readonly beeId: string | null;
    readonly outputs: any[];
    addOutput(stack: any): void;
    clearOutputs(): void;
    setOutputs(stacks: any[]): void;
    cancel(): void;
}

interface ProductiveBeesFlowerCheckEvent {
    readonly level: any;
    readonly dimension: string;
    readonly bee: any;
    readonly beeId: string;
    readonly flowerPos: any;
    readonly flowerState: any;
    readonly flowerBlock: any;
    readonly defaultResult: boolean;
    allow(): void;
    deny(): void;
    setAllowed(allowed: boolean): void;
}

declare namespace ProductiveBees {
    function comb(beeId: string, count?: number): any;
    function combBlock(beeId: string, count?: number): any;
    function combIngredient(beeId: string): any;
    function combBlockIngredient(beeId: string): any;
    function spawnEgg(beeId: string, count?: number): any;
    function gene(attribute: ProductiveBeeGeneAttribute, value: string, purity: number, count?: number): any;
    function typeGene(beeId: string, purity?: number): any;
    function typeHoneyTreat(beeId: string, purity: number): any;
    function honeyTreat(geneMap: Record<string, string>, purity?: number): any;
    function beeCage(level: any, beeId: string, attributes?: Record<string, string>): any;
    function sturdyBeeCage(level: any, beeId: string, attributes?: Record<string, string>): any;
    function chancedOutput(itemOrTag: any, min: number, max: number, chance: number): any;
    function getBeeId(entity: any): string;
    function isConfigurableBee(entity: any): boolean;
    function setConfigurableBeeType(entity: any, beeId: string, resetAttributes: boolean): boolean;
    function getBeeGene(entity: any, attribute: ProductiveBeeGeneAttribute): string | null;
    function getBeeGenes(entity: any): Record<string, string>;
    function setBeeGene(entity: any, attribute: ProductiveBeeGeneAttribute, value: string): boolean;
    function setBeeGenes(entity: any, geneMap: Record<string, string>): boolean;
    function readItemGenes(stack: any): Array<{ attribute: string; value: string; purity: number }>;
    function spawnBee(level: any, beeId: string, x: number, y: number, z: number, attributes?: Record<string, string>): any;
    function getConfigurableBeeIds(): string[];
    function getAllBeeIds(): string[];
    function beeExists(beeId: string): boolean;
    function getBeeData(beeId: string): any;
    function getHiveBeeCount(level: any, pos: any): number;
    function clearRecipeCaches(): void;
}
