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
 * 飞高高事件：所有玩家获得漂浮 + 黑暗效果，持续15秒
 */
data object FlyHighEvent : AbstractGameEvent() {
    override val eventName: String = "飞高高"

    private var activeJob: Job? = null

    private val effectDurationSeconds = 15
    // 与现有事件保持一致使用 *50（若需修正全局可统一改为 *20）
    private val effectDurationTicks = effectDurationSeconds * 50

    private val levitationEffect = StatusEffectInstance(
        StatusEffects.LEVITATION,
        effectDurationTicks,
        0,
        false,
        true,
        true
    )
    private val darknessEffect = StatusEffectInstance(
        StatusEffects.DARKNESS,
        effectDurationTicks,
        0,
        false,
        true,
        true
    )

    override suspend fun callEvent() {
        activeJob?.cancel()

        activeJob = GameCore.coroutineScope.launch {
            val players = GameCore.server?.playerManager?.playerList ?: return@launch

            players.forEach { p ->
                p.addStatusEffect(levitationEffect)
                p.addStatusEffect(darknessEffect)
            }

            Text.literal("飞高高！你开始失控上升，黑暗笼罩视野！注意血量！")
                .withColor(Color(90, 0, 180).rgb)
                .broadcastOverlay()
            SoundEvents.ENTITY_PHANTOM_AMBIENT.broadcast(1.0f, 1.0f)

            delay(effectDurationSeconds * 1000L)

            Text.literal("现在是 信仰之跃!")
                .withColor(Color.GREEN.rgb)
                .broadcastOverlay()
            SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP.broadcast(1.0f, 1.0f)
        }.apply {
            invokeOnCompletion {
                val players = GameCore.server?.playerManager?.playerList ?: return@invokeOnCompletion
                players.forEach { p ->
                    p.removeStatusEffect(StatusEffects.LEVITATION)
                    p.removeStatusEffect(StatusEffects.DARKNESS)
                }
            }
        }
    }

    override suspend fun endEvent() {
        // 取消正在运行的协程
        activeJob?.cancel()
        activeJob = null

        // 主动移除效果（避免等待 invokeOnCompletion 执行时机）
        val players = GameCore.server?.playerManager?.playerList ?: return
        players.forEach { p ->
            p.removeStatusEffect(StatusEffects.LEVITATION)
            p.removeStatusEffect(StatusEffects.DARKNESS)
        }
    }
}