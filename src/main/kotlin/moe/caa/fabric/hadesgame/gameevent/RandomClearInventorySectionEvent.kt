package moe.caa.fabric.hadesgame.gameevent

import moe.caa.fabric.hadesgame.util.sendOverlay
import net.minecraft.item.ItemStack
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.text.Text
import java.awt.Color
import kotlin.random.Random
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
import net.minecraft.server.MinecraftServer

/**
 * 背包破损事件：
 * 每个槽位以 60% 概率保留 -> 收集 -> 填充至 42 个 (最后 1 个未用) -> 打乱 ->
 * 分配：前4 -> 盔甲(36..39)，接下36 -> 主物品栏(0..35)，index 40 -> 副手。
 */
data object RandomClearInventorySectionEvent : AbstractGameEvent() {
    override val eventName: String = "背包破损"

    // 新增：缓存服务端
    private object ServerCache {
        @Volatile
        var server: MinecraftServer? = null

        init {
            ServerLifecycleEvents.SERVER_STARTED.register { server = it }
            ServerLifecycleEvents.SERVER_STOPPED.register { server = null }
        }
    }

    override suspend fun callEvent() {
        val players: List<ServerPlayerEntity> = obtainPlayersSafely()
        players.forEach { handlePlayer(it) }
    }

    // 实现玩家获取
    private fun obtainPlayersSafely(): List<ServerPlayerEntity> {
        val server = ServerCache.server ?: return emptyList()
        return server.playerManager.playerList
    }

    private fun handlePlayer(player: ServerPlayerEntity) {
        val inv = player.inventory
        val collected = ArrayList<ItemStack>()

        // 遍历全部 41 个槽位 (0..40)
        for (slot in 0 until inv.size()) {
            if (Random.nextDouble() < 0.6) {
                collected += inv.getStack(slot).copy()
            }
        }

        // 填充到 42
        while (collected.size <= 41) {
            collected += ItemStack.EMPTY
        }

        collected.shuffle()

        // 写回：盔甲 36..39 (前4个)
        for (i in 0 until 4) {
            inv.setStack(36 + i, collected[i])
        }
        // 主物品栏 0..35 (接下36个)
        for (i in 0 until 36) {
            inv.setStack(i, collected[i + 4])
        }
        // 副手 40
        inv.setStack(40, collected[40])

        inv.updateItems()

        Text.literal("背包遭受破损！").withColor(Color(255, 80, 80).rgb)
            .append(Text.literal(" 已随机重组。").withColor(Color.LIGHT_GRAY.rgb))
            .sendOverlay(player)
    }
}