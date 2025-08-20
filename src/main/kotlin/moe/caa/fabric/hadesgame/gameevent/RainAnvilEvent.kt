package moe.caa.fabric.hadesgame.gameevent

import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import moe.caa.fabric.hadesgame.GameCore
import moe.caa.fabric.hadesgame.util.broadcastOverlay
import net.minecraft.block.Blocks
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.sound.SoundEvents
import net.minecraft.text.Text
import net.minecraft.util.math.BlockPos
import net.minecraft.world.Heightmap
import java.awt.Color
import kotlin.random.Random

/**
 * 铁砧雨事件：在玩家上空生成下落铁砧，持续 ~30 秒（每秒一轮）
 */
data object RainAnvilEvent : AbstractGameEvent() {
    override val eventName: String = "铁砧雨"

    private var job: Job? = null

    // 运行次数（秒）
    private val runTimes = 30
    // 每次两侧随机偏移范围（-4..4 但不为 0 时更具威胁; 保持与原 Java 逻辑接近）
    private val horizontalRange = 4

    override suspend fun callEvent() {
        job?.cancel()

        job = GameCore.coroutineScope.launch {
            Text.literal("铁砧雨来临！注意头顶！")
                .withColor(Color(180, 180, 180).rgb)
                .broadcastOverlay()
            SoundEvents.BLOCK_ANVIL_LAND.playToAll()

            repeat(runTimes) { _ ->
                if (!isActive) return@launch
                val players = GameCore.server?.playerManager?.playerList ?: return@launch
                players
                    .filter { !it.isSpectator && !it.isCreative }
                    .forEach { spawnAnvilAbove(it) }

                delay(1000L)
            }

            Text.literal("铁砧雨结束。")
                .withColor(Color(120, 200, 255).rgb)
                .broadcastOverlay()
            SoundEvents.BLOCK_ANVIL_DESTROY.playToAll()
        }
    }

    private fun spawnAnvilAbove(player: ServerPlayerEntity) {
        // val world = player.serverWorld
        val world = player.world // ServerWorld
        val baseX = player.blockX
        val baseZ = player.blockZ

        val x = baseX + Random.nextInt(-horizontalRange, horizontalRange + 1)
        val z = baseZ + Random.nextInt(-horizontalRange, horizontalRange + 1)

        // 基础生成高度：玩家上方 10 格 或 地形顶再 +10 取较高
        val topY = world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z)
        val desiredY = maxOf(player.blockY + 10, topY + 10)
        // 限制最高只比玩家再高 50（与原逻辑一致）
        if (desiredY > player.y + 50) return

        val pos = BlockPos(x, desiredY, z)
        // 避免覆盖实体站立的方块（可选）
        if (!world.isAir(pos)) return

        world.setBlockState(pos, Blocks.ANVIL.defaultState)
        world.updateNeighbors(pos, Blocks.ANVIL)
    }

    override suspend fun endEvent() {
        job?.cancel()
        job = null
    }

    // 简单音效工具
    private fun net.minecraft.sound.SoundEvent.playToAll(volume: Float = 1f, pitch: Float = 1f) {
        GameCore.server?.playerManager?.playerList?.forEach {
            // it.playSound(this, it.x, it.y, it.z, volume, pitch)
            it.playSound(this, volume, pitch)
        }
    }
}