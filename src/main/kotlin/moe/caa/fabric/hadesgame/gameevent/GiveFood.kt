package moe.caa.fabric.hadesgame.gameevent

import moe.caa.fabric.hadesgame.util.broadcast
import moe.caa.fabric.hadesgame.util.eventSwap
import moe.caa.fabric.hadesgame.util.sendOverlay
import net.minecraft.item.ItemStack
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.sound.SoundEvents
import net.minecraft.text.Text
import java.awt.Color
import kotlin.random.Random

object GiveFood : AbstractGameEvent() {
    override val eventName = "免费食物"

    override suspend fun callEvent() {
        eventSwap({ it }) { self, _, _ ->
            // 每个玩家独立计算奖励
            val message = Text.literal("你获得了 ").withColor(Color(255, 215, 0).rgb)

            // 50% 概率获得金苹果
            val gotGoldenApple = Random.nextBoolean()
            if (gotGoldenApple) {
                val goldenApple = ItemStack(net.minecraft.item.Items.GOLDEN_APPLE, 1)
                self.inventory.insertStack(goldenApple)
                message.append(Text.literal("1 个金苹果").withColor(Color.YELLOW.rgb))
            }

            // 随机获得 1-4 个面包
            val breadCount = Random.nextInt(1, 5)
            val bread = ItemStack(net.minecraft.item.Items.BREAD, breadCount)
            self.inventory.insertStack(bread)
            if (gotGoldenApple) {
                message.append(Text.literal(" 和 "))
            }
            message.append(Text.literal("$breadCount 个面包").withColor(Color(255, 223, 186).rgb))

            // 发送提示信息
            message.sendOverlay(self)
        }
        SoundEvents.ENTITY_PLAYER_LEVELUP.broadcast(100F, 1F)
    }
}