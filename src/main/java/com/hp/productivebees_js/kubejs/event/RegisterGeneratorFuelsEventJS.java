package com.hp.productivebees_js.kubejs.event;

import com.hp.productivebees_js.core.GeneratorFuelRule;
import dev.latvian.mods.kubejs.event.KubeEvent;
import dev.latvian.mods.kubejs.typings.Info;
import dev.latvian.mods.kubejs.typings.Param;
import dev.latvian.mods.rhino.util.HideFromJS;

import java.util.ArrayList;
import java.util.List;

// 蜂蜜发电机自定义流体燃料与物品转液体燃料的热重载注册事件（支持 /reload 与可选 JEI 展示）。
@Info("注册蜂蜜发电机自定义流体燃料与物品转液体规则（支持 #标签、/reload 与 JEI 展示）")
public class RegisterGeneratorFuelsEventJS implements KubeEvent {
    private final List<GeneratorFuelRule.FluidFuel> fluidFuels = new ArrayList<>();
    private final List<GeneratorFuelRule.ItemFuel> itemFuels = new ArrayList<>();
    private boolean disableDefaultHoney = false;
    private boolean disableDefaultItems = false;

    @Info(value = "添加一种可用于蜂蜜发电机发电的流体或 #流体标签", params = {
            @Param(name = "fluidOrTag", value = "流体 ID 或 #流体标签（如 'minecraft:lava'、'#c:biofuel'）"),
            @Param(name = "energyPerTick", value = "每 tick 产电量（FE/t，<=0 表示沿用本体配置）"),
            @Param(name = "fluidPerTick", value = "每 tick 消耗流体量（mB/t，<=0 表示沿用本体配置）")
    })
    public void addFluid(String fluidOrTag, int energyPerTick, int fluidPerTick) {
        fluidFuels.add(new GeneratorFuelRule.FluidFuel(fluidOrTag.trim(), energyPerTick, fluidPerTick));
    }

    @Info("添加一种液体燃料并沿用本体默认的每 tick 消耗速率")
    public void addFluid(String fluidOrTag, int energyPerTick) {
        addFluid(fluidOrTag, energyPerTick, 0);
    }

    @Info(value = "添加一个放入蜂蜜发电机输入槽即可转化为流体的物品或 #物品标签", params = {
            @Param(name = "itemOrTag", value = "物品 ID 或 #物品标签"),
            @Param(name = "fluidId", value = "转化产生的流体 ID（如 'productivebees:honey'）"),
            @Param(name = "fluidAmount", value = "每个物品转化的流体量（mB）"),
            @Param(name = "remainderItemId", value = "可选返还容器物品 ID（如 'minecraft:glass_bottle'，为空则不返还）")
    })
    public void addItem(String itemOrTag, String fluidId, int fluidAmount, String remainderItemId) {
        itemFuels.add(new GeneratorFuelRule.ItemFuel(
                itemOrTag.trim(),
                fluidId.trim(),
                Math.max(1, fluidAmount),
                remainderItemId != null ? remainderItemId.trim() : ""
        ));
    }

    @Info("添加一个转化为蜂蜜发电机液体的固体物品（无返还容器）")
    public void addItem(String itemOrTag, String fluidId, int fluidAmount) {
        addItem(itemOrTag, fluidId, fluidAmount, "");
    }

    @Info("关闭蜂蜜发电机默认接收 #productivebees:honey 蜂蜜流体的行为（仅使用自定义流体燃料）")
    public void disableDefaultHoney(boolean disable) {
        this.disableDefaultHoney = disable;
    }

    @Info("关闭蜂蜜发电机默认对蜂蜜瓶、蜂蜜块、蜂蜜桶的内置转化逻辑")
    public void disableDefaultItems(boolean disable) {
        this.disableDefaultItems = disable;
    }

    @HideFromJS
    public List<GeneratorFuelRule.FluidFuel> getFluidFuels() {
        return List.copyOf(fluidFuels);
    }

    @HideFromJS
    public List<GeneratorFuelRule.ItemFuel> getItemFuels() {
        return List.copyOf(itemFuels);
    }

    @HideFromJS
    public boolean isDisableDefaultHoney() {
        return disableDefaultHoney;
    }

    @HideFromJS
    public boolean isDisableDefaultItems() {
        return disableDefaultItems;
    }
}
