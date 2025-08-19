package moe.caa.fabric.hadesgame.gameevent

import moe.caa.fabric.hadesgame.util.broadcast
import moe.caa.fabric.hadesgame.util.eventSwap
import moe.caa.fabric.hadesgame.util.sendOverlay
import net.minecraft.item.ItemStack
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.sound.SoundEvents
import net.minecraft.text.Text
import java.awt.Color

object GiveFood : AbstractGameEvent() {
    override val eventName = "免费食物"

    override suspend fun callEvent() {
        eventSwap({ it }) { self, _, _ ->
            val goldenApple = ItemStack(net.minecraft.item.Items.GOLDEN_APPLE, 1)
            self.inventory.insertStack(goldenApple)
            val bread = ItemStack(net.minecraft.item.Items.BREAD, 3)
            self.inventory.insertStack(bread)
            Text.literal("你获得了一个 ").withColor(Color(255, 215, 0).rgb)
                .append(Text.literal("金苹果").withColor(Color.YELLOW.rgb))
                .append(Text.literal(" 和 3 个面包").withColor(Color(255, 223, 186).rgb))
                .sendOverlay(self)
        }
        SoundEvents.ENTITY_PLAYER_LEVELUP.broadcast(100F, 1F)
    }
}