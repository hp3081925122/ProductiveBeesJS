package com.hp.productivebees_js.kubejs;

import com.hp.productivebees_js.kubejs.event.BeeBreedingEventJS;
import com.hp.productivebees_js.kubejs.event.BeeConversionEventJS;
import com.hp.productivebees_js.kubejs.event.BeePollinationEventJS;
import com.hp.productivebees_js.kubejs.event.BeeReleaseEventJS;
import com.hp.productivebees_js.kubejs.event.CentrifugeCompleteEventJS;
import com.hp.productivebees_js.kubejs.event.EntityFilterEventJS;
import com.hp.productivebees_js.kubejs.event.FlowerCheckEventJS;
import com.hp.productivebees_js.kubejs.event.GeneExtractEventJS;
import com.hp.productivebees_js.kubejs.event.HiveProduceEventJS;
import com.hp.productivebees_js.kubejs.event.RegisterBeesEventJS;
import com.hp.productivebees_js.kubejs.event.RegisterBlockBreakSpawnsEventJS;
import com.hp.productivebees_js.kubejs.event.RegisterCustomFlowersEventJS;
import com.hp.productivebees_js.kubejs.event.RegisterGeneratorFuelsEventJS;
import com.hp.productivebees_js.kubejs.event.ValidUpgradesEventJS;
import dev.latvian.mods.kubejs.event.EventGroup;
import dev.latvian.mods.kubejs.event.EventHandler;
import dev.latvian.mods.kubejs.typings.Info;

// ProductiveBeesJS 统一事件组（ProductiveBeesEvents.*）：涵盖蜜蜂声明式注册/修改/禁用、自定义燃料/破块生蜂/花朵规则与 10 大运行时钩子。
@Info("ProductiveBeesJS 事件组（ProductiveBeesEvents.*）：声明式蜜蜂注册、自定义机制规则与运行时全链路钩子")
public interface ProductiveBeesEvents {
    EventGroup GROUP = EventGroup.of("ProductiveBeesEvents");

    // 1. 声明式蜜蜂定义事件（启动期双端共享 + 服务端热重载覆写）
    @Info("startup_scripts：注册全新可配置蜜蜂、修改或禁用本体蜜蜂（双端一致，自动生成多语言名称/JEI 描述并进入创造标签页）")
    EventHandler REGISTER_BEES = GROUP.startup("registerBees", () -> RegisterBeesEventJS.class);

    @Info("server_scripts：服务端 /reload 时触发的蜜蜂热重载新增、增量修改或禁用事件")
    EventHandler SERVER_BEES = GROUP.server("serverBees", () -> RegisterBeesEventJS.class);

    // 2. 热重载自定义机制规则（自动同步客户端并支持可选 JEI 展示）
    @Info("server_scripts：注册蜂蜜发电机自定义流体燃料与物品转液体规则（支持 #标签、/reload 与 JEI 展示）")
    EventHandler GENERATOR_FUELS = GROUP.server("registerGeneratorFuels", () -> RegisterGeneratorFuelsEventJS.class);

    @Info("server_scripts：注册破坏方块或 #标签时概率生成蜜蜂的规则，并可关闭本体可可豆/幽暗瓜内置生成（支持 /reload 与 JEI 展示）")
    EventHandler BLOCK_BREAK_SPAWNS = GROUP.server("registerBlockBreakSpawns", () -> RegisterBlockBreakSpawnsEventJS.class);

    @Info("server_scripts：为任意蜜蜂（或 '*' 通配全部蜜蜂）声明式追加额外合法采蜜花朵方块、物品、流体或生物")
    EventHandler CUSTOM_FLOWERS = GROUP.server("registerCustomFlowers", () -> RegisterCustomFlowersEventJS.class);

    // 3. 桥接 ProductiveLib 原生运行时事件（无监听器时零额外开销）
    @Info("server_scripts：蜜蜂采蜜完成时触发（桥接 BeePollinationCompleteEvent，可编写自定义采蜜后效果）")
    EventHandler BEE_POLLINATION = GROUP.server("beePollination", () -> BeePollinationEventJS.class)
            .hasResult();

    @Info("server_scripts：蜜蜂从蜂箱或独居巢释放时触发（桥接 BeeReleaseEvent，含模拟模式，支持 cancel()）")
    EventHandler BEE_RELEASE = GROUP.server("beeRelease", () -> BeeReleaseEventJS.class)
            .hasResult();

    @Info("server_scripts：机器/蜂箱校验升级卡合法性时触发（桥接 CollectValidUpgradesEvent，可增删允许插入的升级卡）")
    EventHandler VALID_UPGRADES = GROUP.server("validUpgrades", () -> ValidUpgradesEventJS.class);

    @Info("server_scripts：实体过滤升级卡右键生物录入过滤器时触发（桥接 AddEntityToFilterEvent，可修改键值或 cancel()）")
    EventHandler ENTITY_FILTER = GROUP.server("entityFilter", () -> EntityFilterEventJS.class)
            .hasResult();

    // 4. Mixin 扩展高频运行时钩子（无监听器时直接短路，零额外开销）
    @Info("server_scripts：高级蜂箱结算蜜蜂产出前触发，可动态增删改产出物品列表或调用 event.cancel()")
    EventHandler HIVE_PRODUCE = GROUP.server("hiveProduce", () -> HiveProduceEventJS.class)
            .hasResult();

    @Info("server_scripts：离心机/电动离心机/加热离心机结算配方产出前触发，可修改物品与流体产出或 cancel()")
    EventHandler CENTRIFUGE_COMPLETE = GROUP.server("centrifugeComplete", () -> CentrifugeCompleteEventJS.class)
            .hasResult();

    @Info("server_scripts：玩家拿物品右键蜜蜂触发转化时触发，可 cancel() 或动态替换目标蜜蜂 ID")
    EventHandler BEE_CONVERSION = GROUP.server("beeConversion", () -> BeeConversionEventJS.class)
            .hasResult();

    @Info("server_scripts：蜜蜂自然交配或繁殖室繁殖产生子代时触发，可 cancel() 或动态替换子代蜜蜂 ID")
    EventHandler BEE_BREEDING = GROUP.server("beeBreeding", () -> BeeBreedingEventJS.class)
            .hasResult();

    @Info("server_scripts：基因提取/采样时触发（装瓶机活塞压榨、离心机提基因瓶、蜂箱基因采样升级），可修改产物基因列表或 cancel()")
    EventHandler GENE_EXTRACT = GROUP.server("geneExtract", () -> GeneExtractEventJS.class)
            .hasResult();

    @Info("server_scripts：蜜蜂检查花朵位置合法性时的动态判定钩子，可按维度/天气/坐标等条件调用 event.allow() 或 event.deny()")
    EventHandler FLOWER_CHECK = GROUP.server("flowerCheck", () -> FlowerCheckEventJS.class);
}
