package moe.caa.fabric.hadesgame.gameevent

import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import moe.caa.fabric.hadesgame.GameCore
import moe.caa.fabric.hadesgame.util.broadcast
import moe.caa.fabric.hadesgame.util.broadcastOverlay
import moe.caa.fabric.hadesgame.util.getPlayers
import net.fabricmc.fabric.api.event.player.AttackBlockCallback
import net.fabricmc.fabric.api.event.player.AttackEntityCallback
import net.fabricmc.fabric.api.event.player.UseItemCallback
import net.minecraft.entity.EquipmentSlot
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.item.*
import net.minecraft.sound.SoundEvents
import net.minecraft.text.Text
import net.minecraft.util.ActionResult
import java.awt.Color

data object PrimitiveEra : AbstractGameEvent() {
    override val eventName = "原始时代"

    private var durationJob: Job? = null
    private var enforceJob: Job? = null
    @Volatile private var active = false

    override fun initEvent() {
        UseItemCallback.EVENT.register { player, world, hand ->
            if (!world.isClient && active && isTool(player.getStackInHand(hand))) ActionResult.FAIL else ActionResult.PASS
        }
        AttackBlockCallback.EVENT.register { player, world, hand, pos, direction ->
            if (!world.isClient && active && isTool(player.getStackInHand(hand))) ActionResult.FAIL else ActionResult.PASS
        }
        AttackEntityCallback.EVENT.register { player, world, hand, entity, _ ->
            if (!world.isClient && active && isTool(player.getStackInHand(hand))) ActionResult.FAIL else ActionResult.PASS
        }
    }

    private fun isTool(stack: ItemStack): Boolean {
        if (stack.isEmpty) return false
        val item = stack.item
        // 通过类名字符串规避缺失的 ArmorItem / ElytraItem（不产生编译依赖）
        val simple = item::class.java.simpleName
        if (simple == "ArmorItem" || simple == "ElytraItem") return false

        if (item is BowItem ||
            item is CrossbowItem ||
            item is TridentItem ||
            item is ShearsItem ||
            item is ShieldItem ||
            item is FishingRodItem
        ) return true

        // 其它可损耗物品（斧/镐/锹/锄/剑等）视为工具
        return stack.isDamageable
    }

    override suspend fun callEvent() {
        endEvent() // 取消旧状态

        active = true

        // 持续卸下盔甲
        enforceJob = GameCore.coroutineScope.launch {
            while (isActive && active) {
                enforceArmorRemoval()
                delay(5 * 50L) // 每 5 tick (~250ms)
            }
        }

        durationJob = GameCore.coroutineScope.launch {
            // 35 秒
            delay(35_000L)
            active = false
            Text.literal("原始时代效果已失效").withColor(Color.ORANGE.rgb).broadcastOverlay()
            SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP.broadcast(1F, 1F)
        }

        Text.literal("原始时代效果已生效").withColor(Color.ORANGE.rgb).broadcastOverlay()
        SoundEvents.BLOCK_ANVIL_LAND.broadcast(0.7F, 1.2F)
    }

    private fun enforceArmorRemoval() {
        for (player in getPlayers()) {
            removeArmor(player)
        }
    }

    private fun removeArmor(player: PlayerEntity) {
        val slots = arrayOf(
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
        )
        var changed = false
        for (slot in slots) {
            val stack = player.getEquippedStack(slot)
            if (!stack.isEmpty) {
                val copy = stack.copy()
                player.equipStack(slot, ItemStack.EMPTY)
                if (!player.inventory.insertStack(copy)) {
                    player.dropItem(copy, true)
                }
                changed = true
            }
        }
        if (changed) player.inventory.markDirty()
    }

    override suspend fun endEvent() {
        active = false
        durationJob?.cancel()
        enforceJob?.cancel()
    }
}