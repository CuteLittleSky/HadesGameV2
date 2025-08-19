package moe.caa.fabric.hadesgame.gameevent

import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import moe.caa.fabric.hadesgame.GameCore
import moe.caa.fabric.hadesgame.util.broadcast
import moe.caa.fabric.hadesgame.util.broadcastOverlay
import net.minecraft.block.Blocks
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.sound.SoundEvents
import net.minecraft.text.Text
import net.minecraft.util.math.BlockPos
import java.awt.Color

data object TNTRunEvent : AbstractGameEvent() {
    override val eventName = "梯恩梯润"

    private var activeJob: Job? = null

    override fun initEvent() {
        // 无需注册监听器，逻辑在协程中处理
    }

    override suspend fun callEvent() {
        activeJob?.cancel()

        Text.literal("TNTRun已开始！脚下方块会消失！")
            .withColor(Color.ORANGE.rgb)
            .broadcastOverlay()
        SoundEvents.ENTITY_TNT_PRIMED.broadcast(1.0F, 1.0F)

        activeJob = GameCore.coroutineScope.launch {
            repeat(120) { // 120次，每次间隔5tick（0.25秒），共约30秒
                GameCore.server?.playerManager?.playerList?.forEach { player ->
                    if (!player.isSpectator) {
                        val pos = player.blockPos.down()
                        val world = player.world
                        val state = world.getBlockState(pos)
                        if (state.block != Blocks.AIR) {
                            // 延迟5tick后破坏方块
                            launch {
                                delay(5 * 50L) // 5tick = 0.25秒
                                world.breakBlock(pos, true)
                            }
                        }
                    }
                }
                delay(5 * 50L) // 每5tick执行一次
            }
            Text.literal("TNTRun已结束！")
                .withColor(Color.RED.rgb)
                .broadcastOverlay()
            SoundEvents.ENTITY_GENERIC_EXPLODE.value().broadcast(1.0F, 1.0F)
        }
    }

    override suspend fun endEvent() {
        activeJob?.cancel()
    }
}