package moe.caa.fabric.hadesgame.gameevent

import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import moe.caa.fabric.hadesgame.GameCore
import moe.caa.fabric.hadesgame.util.broadcast
import moe.caa.fabric.hadesgame.util.playSound
import moe.caa.fabric.hadesgame.util.getPlayers
import net.minecraft.block.Block
import net.minecraft.block.Blocks
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.sound.SoundCategory
import net.minecraft.sound.SoundEvents
import net.minecraft.util.math.BlockPos
import net.minecraft.world.GameMode
import net.minecraft.world.World
import java.util.concurrent.ThreadLocalRandom

object GoldHereEvent : AbstractGameEvent() {
    override val eventName = "发大财啦"

    private val eventJobs = mutableListOf<Job>()
    private val lastPosMap = mutableMapOf<ServerPlayerEntity, BlockPos>()

    override suspend fun callEvent() {
        val random = ThreadLocalRandom.current()
        val job = GameCore.coroutineScope.launch {
            repeat(60) { count ->
                if (count >= 60) return@launch
                getPlayers().filter { it.interactionManager.gameMode == GameMode.SURVIVAL }.forEach { player ->
                    val location = player.blockPos.down()
                    val world = player.world

                    val block: Block = when (random.nextInt(100)) {
                        in 0..15 -> Blocks.COAL_ORE
                        in 16..30 -> Blocks.COPPER_ORE
                        in 31..40 -> Blocks.IRON_ORE
                        in 41..60 -> Blocks.GOLD_ORE
                        in 61..70 -> Blocks.DIAMOND_ORE
                        in 71..80 -> Blocks.EMERALD_ORE
                        in 81..90 -> Blocks.REDSTONE_ORE
                        else -> Blocks.LAPIS_ORE
                    }

                    SoundEvents.BLOCK_STONE_PLACE.playSound(player, 1f, 1f)

                    if (location != lastPosMap[player]) {
                        lastPosMap[player] = location
                        world.breakBlock(location, false)
                        world.setBlockState(location, block.defaultState)
                        world.updateNeighbors(location, block)

                        GameCore.coroutineScope.launch {
                            delay(20 * 4L)
                            world.breakBlock(location, false)
                            world.setBlockState(location, Blocks.LAVA.defaultState)
                            world.updateNeighbors(location, Blocks.LAVA)
                        }
                    }
                }
                delay(10 * 50L) // 每 10 tick 执行一次
            }
        }
        eventJobs.add(job)
    }

    override suspend fun endEvent() {
        eventJobs.forEach { it.cancel() }
        eventJobs.clear()
    }
}

// Extension for blockPos
val ServerPlayerEntity.blockPos: BlockPos
    get() = this.blockPos