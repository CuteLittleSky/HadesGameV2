package moe.caa.fabric.hadesgame.gameevent

import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import moe.caa.fabric.hadesgame.GameCore
import moe.caa.fabric.hadesgame.util.broadcast
import moe.caa.fabric.hadesgame.util.broadcastOverlay
import net.minecraft.entity.effect.StatusEffectInstance
import net.minecraft.entity.effect.StatusEffects
import net.minecraft.sound.SoundEvents
import net.minecraft.text.Text
import java.awt.Color

/**
 * 黑暗侵袭事件：所有玩家获得失明+挖掘疲劳I效果，持续30秒
 */
data object DarknessInvasionEvent : AbstractGameEvent() {
    override val eventName = "黑暗侵袭"

    private var activeJob: Job? = null

    private val effectDurationSeconds = 45 // 效果持续时间（秒）
    private val effectDurationTicks = effectDurationSeconds * 50
    private val blindnessEffect = StatusEffectInstance(
        StatusEffects.BLINDNESS,
        effectDurationTicks,
        0,
        false,
        true,
        true
    )
    private val miningFatigueEffect = StatusEffectInstance(
        StatusEffects.MINING_FATIGUE,
        effectDurationTicks,
        0,
        false,
        true,
        true
    )

    override suspend fun callEvent() {
        activeJob?.cancel()

        activeJob = GameCore.coroutineScope.launch {
            val onlinePlayers = GameCore.server?.playerManager?.playerList ?: return@launch

            // 应用效果
            onlinePlayers.forEach { player ->
                player.addStatusEffect(blindnessEffect)
                player.addStatusEffect(miningFatigueEffect)
            }

            Text.literal("黑暗侵袭！视线被笼罩，挖掘变得异常艰难！")
                .withColor(Color.DARK_GRAY.rgb)
                .broadcastOverlay()
            SoundEvents.ENTITY_WITCH_AMBIENT.broadcast(1.0F, 1.2F)

            // 等待效果结束
            delay(effectDurationSeconds * 1000L)

            // 效果结束提示
            Text.literal("黑暗消散，视线与力量恢复！")
                .withColor(Color.GREEN.rgb)
                .broadcastOverlay()
            SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP.broadcast(1.0F, 1.0F)
        }.apply {
            invokeOnCompletion {
                // 确保效果移除
                val onlinePlayers = GameCore.server?.playerManager?.playerList ?: return@invokeOnCompletion
                onlinePlayers.forEach { player ->
                    player.removeStatusEffect(StatusEffects.BLINDNESS)
                    player.removeStatusEffect(StatusEffects.MINING_FATIGUE)
                }
            }
        }
    }

    override suspend fun endEvent() {
        activeJob?.cancel()
    }
}
