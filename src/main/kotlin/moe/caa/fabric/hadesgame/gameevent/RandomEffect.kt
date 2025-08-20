package moe.caa.fabric.hadesgame.gameevent

import moe.caa.fabric.hadesgame.GameCore
import moe.caa.fabric.hadesgame.util.broadcastOverlay
import moe.caa.fabric.hadesgame.util.broadcast
import net.minecraft.entity.effect.StatusEffectInstance
import net.minecraft.entity.effect.StatusEffects
import net.minecraft.registry.entry.RegistryEntry
import net.minecraft.entity.effect.StatusEffect
import net.minecraft.sound.SoundEvents
import net.minecraft.text.Text
import java.awt.Color
import kotlin.random.Random

/**
 * 随机给予全部生存玩家一个状态效果（带权重，含正负面）
 */
data object RandomEffectEvent : AbstractGameEvent() {
    override val eventName: String = "随机效果"

    private data class WeightedEffect(val effect: RegistryEntry<StatusEffect>, val weight: Int)

    // 权重池
    private val effectPool: List<WeightedEffect> = buildList {
        // 正面
        add(WeightedEffect(StatusEffects.SPEED, 4))
        add(WeightedEffect(StatusEffects.STRENGTH, 3))
        add(WeightedEffect(StatusEffects.REGENERATION, 2))
        add(WeightedEffect(StatusEffects.RESISTANCE, 3))
        add(WeightedEffect(StatusEffects.HASTE, 4))
        add(WeightedEffect(StatusEffects.ABSORPTION, 2))
        add(WeightedEffect(StatusEffects.NIGHT_VISION, 2))
        add(WeightedEffect(StatusEffects.FIRE_RESISTANCE, 3))
        add(WeightedEffect(StatusEffects.WATER_BREATHING, 2))
        add(WeightedEffect(StatusEffects.JUMP_BOOST, 2))
        add(WeightedEffect(StatusEffects.SATURATION, 1))

        // 负面
        add(WeightedEffect(StatusEffects.SLOWNESS, 2))
        add(WeightedEffect(StatusEffects.WEAKNESS, 2))
        add(WeightedEffect(StatusEffects.MINING_FATIGUE, 1))
        add(WeightedEffect(StatusEffects.POISON, 1))
        add(WeightedEffect(StatusEffects.WITHER, 1))
        add(WeightedEffect(StatusEffects.BLINDNESS, 1))
        add(WeightedEffect(StatusEffects.HUNGER, 1))
        add(WeightedEffect(StatusEffects.UNLUCK, 1))
    }

    private fun pickRandomEffect(): RegistryEntry<StatusEffect> {
        val total = effectPool.sumOf { it.weight }
        var r = Random.nextInt(total)
        for (we in effectPool) {
            if (r < we.weight) return we.effect
            r -= we.weight
        }
        return effectPool.last().effect
    }

    override suspend fun callEvent() {
        val server = GameCore.server ?: return
        val durationTicks = 20 * 60 * 1
        val amplifier = 1

        val counter = LinkedHashMap<String, Int>()
        var applied = 0

        server.playerManager.playerList.forEach { sp ->
            if (!sp.interactionManager.gameMode.isSurvivalLike) return@forEach
            val effectEntry = pickRandomEffect()
            sp.addStatusEffect(StatusEffectInstance(effectEntry, durationTicks, amplifier))
            val name = effectEntry.value().name.string
            counter[name] = (counter[name] ?: 0) + 1
            applied++
        }

        if (applied == 0) return

        Text.literal("你已获得随机效果")
            .withColor(Color.CYAN.rgb)
            .broadcastOverlay()

        SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP.broadcast(1f, 1f)
    }

    override suspend fun endEvent() {
        // 无需清理
    }
}