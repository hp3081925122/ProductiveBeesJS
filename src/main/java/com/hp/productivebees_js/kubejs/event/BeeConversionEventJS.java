package com.hp.productivebees_js.kubejs.event;

import com.hp.productivebees_js.core.BeeIdUtil;
import dev.latvian.mods.kubejs.event.KubeEvent;
import dev.latvian.mods.kubejs.typings.Info;
import dev.latvian.mods.rhino.util.HideFromJS;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

// 玩家手持物品右键蜜蜂触发转化时的拦截与改写事件。
@Info("玩家手持物品右键转化蜜蜂时触发：可 cancel() 阻止转化，或通过 setResultBeeId(...) 动态替换转化产物蜜蜂")
public class BeeConversionEventJS implements KubeEvent {
    private final ServerLevel level;
    private final Player player;
    private final Bee sourceBee;
    private final ItemStack heldItem;
    @Nullable
    private String resultBeeId;
    private boolean consumeItem;

    public BeeConversionEventJS(
            ServerLevel level,
            Player player,
            Bee sourceBee,
            ItemStack heldItem,
            @Nullable String resultBeeId,
            boolean consumeItem
    ) {
        this.level = level;
        this.player = player;
        this.sourceBee = sourceBee;
        this.heldItem = heldItem;
        this.resultBeeId = resultBeeId;
        this.consumeItem = consumeItem;
    }

    @Info("获取当前服务端维度")
    public ServerLevel getLevel() {
        return level;
    }

    @Info("获取交互玩家")
    public Player getPlayer() {
        return player;
    }

    @Info("获取被转化的源蜜蜂实体")
    public Bee getSourceBee() {
        return sourceBee;
    }

    @Info("获取源蜜蜂的规范化类型 ID")
    public String getSourceBeeId() {
        return BeeIdUtil.getEntityBeeId(sourceBee);
    }

    @Info("获取玩家手持的转化物品栈")
    public ItemStack getItem() {
        return heldItem;
    }

    @Nullable
    @Info("获取即将转化成的目标蜜蜂 ID（若原配方未命中或概率未触发则为 null）")
    public String getResultBeeId() {
        return resultBeeId;
    }

    @Info("覆写转化产出的目标蜜蜂 ID（简写自动补全 productivebees:；传 null 表示不转化）")
    public void setResultBeeId(@Nullable String beeId) {
        if (beeId == null || beeId.isBlank()) {
            this.resultBeeId = null;
        } else {
            this.resultBeeId = BeeIdUtil.normalizeBeeId(beeId).toString();
        }
    }

    @Info("本次转化是否消耗玩家手持物品（创造模式除外）")
    public boolean isConsumeItem() {
        return consumeItem;
    }

    @Info("设置本次转化是否消耗玩家手持物品")
    public void setConsumeItem(boolean consumeItem) {
        this.consumeItem = consumeItem;
    }

    @HideFromJS
    public boolean hasResultBee() {
        return resultBeeId != null && !resultBeeId.isBlank();
    }
}
