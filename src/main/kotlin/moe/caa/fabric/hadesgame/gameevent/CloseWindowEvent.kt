package moe.caa.fabric.hadesgame.gameevent

import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import moe.caa.fabric.hadesgame.GameCore
import moe.caa.fabric.hadesgame.util.broadcast
import moe.caa.fabric.hadesgame.util.broadcastOverlay
import net.minecraft.entity.ItemEntity
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.sound.SoundEvents
import net.minecraft.text.Text
import java.awt.Color

data object CloseWindowEvent : AbstractGameEvent() {
    override val eventName = "行为管制"

    private var activeJob: Job? = null

    override suspend fun callEvent() {
        // 取消之前可能存在的任务
        activeJob?.cancel()

        activeJob = GameCore.coroutineScope.launch {
            // 广播事件开始提示
            Text.literal("行为管制效果已生效！").withColor(Color.GREEN.rgb).broadcastOverlay()
            SoundEvents.BLOCK_NOTE_BLOCK_PLING.value().broadcast(1F, 1F)

            val duration = 60 * 1000L // 持续60秒
            val endTime = System.currentTimeMillis() + duration

            try {
                // 每Minecraft Tick（~50ms）执行一次关窗操作
                while (System.currentTimeMillis() < endTime) {
                    GameCore.server.playerManager.playerList.forEach { player ->
                        closePlayerWindowSafely(player)
                        preventItemPickup(player)
                    }
                    delay(50) // 每Tick执行一次
                }
            } finally {
                // 确保任务结束时恢复状态
                Text.literal("行为管制效果已失效！").withColor(Color.RED.rgb).broadcastOverlay()
                SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP.broadcast(1F, 1F)
            }
        }.apply {
            invokeOnCompletion {
                activeJob = null // 确保任务结束时清理引用
            }
        }
    }

    override suspend fun endEvent() {
        activeJob?.cancel()
    }

    /** 判断事件是否正在进行 */
    private fun isEventActive(): Boolean {
        return activeJob != null && activeJob!!.isActive
    }

    /** 安全关闭单个玩家的当前窗口 */
    private fun closePlayerWindowSafely(player: ServerPlayerEntity) {
        try {
            player.closeHandledScreen()
        } catch (e: Exception) {
            // 记录异常日志，避免任务中断
            GameCore.logger.error("关闭玩家窗口时发生错误: ", e)
        }
    }

    /** 阻止玩家拾取物品 */
    private fun preventItemPickup(player: ServerPlayerEntity) {
        val world = player.world
        val nearbyItems = world.getEntitiesByClass(
            ItemEntity::class.java,
            player.boundingBox.expand(1.5), // 扩展范围
        ) { true }

        for (item in nearbyItems) {
            if (item.isAlive) {
                item.setPickupDelay(20) // 使用方法设置拾取延迟
            }
        }
    }
}
