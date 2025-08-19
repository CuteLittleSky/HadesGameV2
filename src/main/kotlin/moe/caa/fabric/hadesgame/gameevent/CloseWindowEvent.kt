package moe.caa.fabric.hadesgame.gameevent

import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import moe.caa.fabric.hadesgame.GameCore
import moe.caa.fabric.hadesgame.util.broadcast
import moe.caa.fabric.hadesgame.util.broadcastOverlay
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
            try {

                // 广播效果启动提示
                broadcastEventStart()

                val duration = 60 * 1000L // 持续60秒
                val endTime = System.currentTimeMillis() + duration

                // 每Minecraft Tick（~50ms）执行一次关窗操作
                while (isActive && System.currentTimeMillis() < endTime) {
                    // 遍历所有在线玩家并关闭他们的窗口
                    GameCore.server.playerManager.playerList.forEach { player ->
                        closePlayerWindowSafely(player)
                    }
                    delay(50) // 每Tick执行一次
                }
            } finally {
                broadcastEventEnd()
            }
        }
    }

    override suspend fun endEvent() {
        activeJob?.cancel()
        activeJob = null
    }

    /** 广播事件开始提示 */
    private fun broadcastEventStart() {
        Text.literal("行为管制效果已生效！").withColor(Color.GREEN.rgb).broadcastOverlay()
        SoundEvents.BLOCK_NOTE_BLOCK_PLING.value().broadcast(1F, 1F)
    }

    /** 广播事件结束提示 */
    private fun broadcastEventEnd() {
        Text.literal("行为管制效果已失效！").withColor(Color.RED.rgb).broadcastOverlay()
        SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP.broadcast(1F, 1F)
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
}
