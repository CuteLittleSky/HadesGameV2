import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import moe.caa.fabric.hadesgame.GameCore
import moe.caa.fabric.hadesgame.gameevent.AbstractGameEvent
import moe.caa.fabric.hadesgame.util.broadcast
import moe.caa.fabric.hadesgame.util.broadcastOverlay
import net.fabricmc.fabric.api.player.PlayerPickupItemEvents
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.item.ItemEntity
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.sound.SoundEvents
import net.minecraft.text.Text
import net.minecraft.util.ActionResult
import java.awt.Color

/**
 * 行为管制事件 - 限时限制玩家操作
 * 禁止拾取物品 + 强制关闭界面（持续60秒）
 */
data object CloseWindowEvent : AbstractGameEvent() {
    override val eventName = "行为管制"

    private var isActive = false

    private var activeJob: Job? = null

    override fun initEvent() {
        PlayerPickupItemEvents.ALLOW_PICKUP.register { player: PlayerEntity, _: ItemEntity ->
            if (isActive) {
                cancel(event)
            }
            }
        }
    }

    override suspend fun callEvent() {
        activeJob?.cancel()
        isActive = true

        activeJob = GameCore.coroutineScope.launch {
            val duration = 60 * 1000L
            val endTime = System.currentTimeMillis() + duration

            Text.literal("行为管制已生效！禁止拾取物品，无法进行界面交互！")
                .withColor(Color.GREEN.rgb)
                .broadcastOverlay()
            SoundEvents.BLOCK_NOTE_BLOCK_PLING.value().broadcast(1F, 1F)

            while (System.currentTimeMillis() < endTime && isActive) {
                GameCore.server?.let { server ->
                    server.playerManager.players.forEach { player ->
                        if (player.gameMode.isSurvivalLike) {
                            player.closeHandledScreen()
                        }
                    }
                }
                delay(50)
            }

            isActive = false
            Text.literal("行为管制已解除！").withColor(Color.RED.rgb).broadcastOverlay()
            SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP.broadcast(1F, 1F)
        }
    }

    override suspend fun endEvent() {
        isActive = false
        activeJob?.cancel()
    }
}
