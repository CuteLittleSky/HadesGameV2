package moe.caa.fabric.hadesgame.gameevent

import moe.caa.fabric.hadesgame.util.broadcast
import moe.caa.fabric.hadesgame.util.sendOverlay
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
import net.minecraft.entity.effect.StatusEffectInstance
import net.minecraft.entity.effect.StatusEffects
import net.minecraft.server.MinecraftServer
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.sound.SoundEvents
import net.minecraft.text.Text
import java.awt.Color

/**
 * 治疗事件：给所有生存玩家瞬间治疗与饱和效果
 */
data object TreatmentEvent : AbstractGameEvent() {
    override val eventName: String = "治疗"

    override suspend fun callEvent() {
        survivalPlayers().forEach { player ->
            player.addStatusEffect(StatusEffectInstance(StatusEffects.INSTANT_HEALTH, 100))
            player.addStatusEffect(StatusEffectInstance(StatusEffects.SATURATION, 100))
            Text.literal("已获得治疗与饱和")
                .withColor(Color(0xFF6699).rgb)
                .sendOverlay(player)
        }
        SoundEvents.ENTITY_PLAYER_LEVELUP.broadcast(1.0f, 1.0f)
    }

    private fun survivalPlayers(): List<ServerPlayerEntity> {
        val server = currentServer() ?: return emptyList()
        return server.playerManager.playerList.filter { !it.isSpectator && !it.isCreative }
    }

    private fun currentServer(): MinecraftServer? = ServerRef.server
}

/**
 * 缓存当前服务器引用，避免使用已弃用的 FabricLoader.gameInstance。
 */
private object ServerRef {
    @Volatile
    var server: MinecraftServer? = null

    init {
        ServerLifecycleEvents.SERVER_STARTED.register { server = it }
        ServerLifecycleEvents.SERVER_STOPPED.register { server = null }
    }
}