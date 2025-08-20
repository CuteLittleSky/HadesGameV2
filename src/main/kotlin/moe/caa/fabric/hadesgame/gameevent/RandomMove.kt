package moe.caa.fabric.hadesgame.gameevent

import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import moe.caa.fabric.hadesgame.GameCore
import moe.caa.fabric.hadesgame.util.broadcast
import moe.caa.fabric.hadesgame.util.broadcastOverlay
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.sound.SoundEvents
import net.minecraft.text.Text
import java.awt.Color
import kotlin.random.Random

/**
 * 昏乱：周期性随机扰动所有玩家的速度
 */
data object RandomMove : AbstractGameEvent() {
    override val eventName: String = "昏乱"

    private var job: Job? = null

    private const val INTERVAL_TICK = 10          // 每次扰动间隔
    private const val REPEAT_TIMES = 90           // 扰动次数 (90*10tick ≈ 45s)
    private const val VELOCITY_DIVISOR = 3.0      // 速度缩放

    override suspend fun callEvent() {
        job?.cancel()

        Text.literal("昏乱效果已生效").withColor(Color.YELLOW.rgb).broadcastOverlay()
        SoundEvents.BLOCK_NOTE_BLOCK_PLING.value().broadcast(1f, 1f)

        job = GameCore.coroutineScope.launch {
            repeat(REPEAT_TIMES) {
                applyAllPlayers()
                delay(INTERVAL_TICK * 50L)
            }
            Text.literal("昏乱效果已结束").withColor(Color.RED.rgb).broadcastOverlay()
            SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP.broadcast(1f, 1f)
        }
    }

    private fun applyAllPlayers() {
        val players = GameCore.server?.playerManager?.playerList ?: return
        players.forEach { applyRandomVelocity(it) }
    }

    private fun applyRandomVelocity(player: ServerPlayerEntity) {
        val vx = (-1 + Random.nextDouble() * 2) / VELOCITY_DIVISOR
        val vy = (-1 + Random.nextDouble() * 2) / VELOCITY_DIVISOR
        val vz = (-1 + Random.nextDouble() * 2) / VELOCITY_DIVISOR
        player.addVelocity(vx, vy, vz)
        player.networkHandler.sendPacket(EntityVelocityUpdateS2CPacket(player))
    }

    override suspend fun endEvent() {
        job?.cancel()
        job = null
    }
}