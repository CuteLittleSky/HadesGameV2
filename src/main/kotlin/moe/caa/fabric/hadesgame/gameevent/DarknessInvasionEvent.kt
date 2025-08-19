package moe.caa.fabric.hadesgame.gameevent

import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import moe.caa.fabric.hadesgame.GameCore
import moe.caa.fabric.hadesgame.gameevent.AbstractGameEvent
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
    private val effectDurationTicks = effectDurationSeconds * 20
    private val blindnessEffect = StatusEffectInstance(
        StatusEffects.BLINDNESS,    // 失明效果
        effectDurationTicks * 50,         // 持续时间
        0,                           // 等级=amplifier+1 → 0对应等级I
        false,                       // 非环境效果（如信标的效果）
        true,                        // 显示粒子效果
        true                         // 显示快捷栏图标
    )
    private val miningFatigueEffect = StatusEffectInstance(
        StatusEffects.MINING_FATIGUE, // 挖掘疲劳效果
        effectDurationTicks,
        0,
        false,
        true,
        true
    )

    override fun initEvent() {}

    override suspend fun callEvent() {
        activeJob?.cancel()

        val onlinePlayers = GameCore.server?.playerManager?.playerList ?: return

        onlinePlayers.forEach { player ->
            player.addStatusEffect(blindnessEffect)
            player.addStatusEffect(miningFatigueEffect)
        }

        Text.literal("黑暗侵袭！视线被笼罩，挖掘变得异常艰难！")
            .withColor(Color.DARK_GRAY.rgb)
            .broadcastOverlay()
        // 播放提示音效（女巫环境声，兼容性更好）
        SoundEvents.ENTITY_WITCH_AMBIENT.broadcast(1.0F, 1.2F)

        // 启动协程：等待效果结束后提示
        activeJob = GameCore.coroutineScope.launch {
            delay(effectDurationSeconds * 1000L)
            Text.literal("黑暗消散，视线与力量恢复！")
                .withColor(Color.GREEN.rgb)
                .broadcastOverlay()
            SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP.broadcast(1.0F, 1.0F)
        }
    }


    override suspend fun endEvent() {
        activeJob?.cancel()
        val onlinePlayers = GameCore.server?.playerManager?.playerList ?: return
        onlinePlayers.forEach { player ->
            player.removeStatusEffect(StatusEffects.BLINDNESS)
            player.removeStatusEffect(StatusEffects.MINING_FATIGUE)
        }
    }
}
