package moe.caa.fabric.hadesgame.gameevent

import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import moe.caa.fabric.hadesgame.GameCore
import moe.caa.fabric.hadesgame.util.broadcastOverlay
import net.minecraft.item.ItemStack
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.text.Text
import net.minecraft.util.math.BlockPos
import java.awt.Color

/**
 * 腐蚀事件：
 * 每 80tick(4秒) 执行一次，共 10 次：
 *  - 破坏玩家附近 (2 格半径立方体) 的方块（掉落物品）
 *  - 对玩家全物品栏(含护甲/副手)可损坏物品附加 23 点耐久损伤
 */
data object CorrosionEvent : AbstractGameEvent() {
    override val eventName: String = "腐蚀"

    private var job: Job? = null

    private val repeatTimes = 10
    private val intervalTicks = 80
    private val intervalMillis = intervalTicks * 50L
    private val radius = 2
    private val damageNum = 23

    override suspend fun callEvent() {
        job?.cancel()

        Text.literal("腐蚀侵袭，大地与装备正在被侵蚀！")
            .withColor(Color(0xAD, 0x55, 0x32).rgb)
            .broadcastOverlay()

        job = GameCore.coroutineScope.launch {
            repeat(repeatTimes) {
                val players = GameCore.server?.playerManager?.playerList ?: return@launch
                players
                    .filter { !it.isSpectator && !it.isCreative }
                    .forEach { corrosion(it) }

                delay(intervalMillis)
            }

            Text.literal("腐蚀气息散去，环境暂时稳定。")
                .withColor(Color(0x55AA55).rgb)
                .broadcastOverlay()
        }
    }

    private fun corrosion(player: ServerPlayerEntity) {
        val world = player.world // 使用 getWorld()
        val pos = player.blockPos

        val minX = pos.x - radius
        val maxX = pos.x + radius
        val minY = pos.y - radius
        val maxY = pos.y + radius
        val minZ = pos.z - radius
        val maxZ = pos.z + radius

        for (y in minY..maxY) {
            for (x in minX..maxX) {
                for (z in minZ..maxZ) {
                    val bp = BlockPos(x, y, z)
                    val state = world.getBlockState(bp)
                    if (state.isAir) continue
                    if (state.getHardness(world, bp) < 0f) continue // 跳过不可破坏
                    world.breakBlock(bp, true, player)
                }
            }
        }

        damageInventory(player)
    }

    private fun damageInventory(player: ServerPlayerEntity) {
        val inv = player.inventory
        for (i in 0 until inv.size()) {
            val stack: ItemStack = inv.getStack(i)
            if (stack.isDamageable) {
                stack.damage = stack.damage + damageNum
            }
        }
    }

    override suspend fun endEvent() {
        job?.cancel()
        job = null
    }
}