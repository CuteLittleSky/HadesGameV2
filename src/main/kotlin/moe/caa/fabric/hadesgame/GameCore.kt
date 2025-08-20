package moe.caa.fabric.hadesgame

import kotlinx.coroutines.*
import moe.caa.fabric.hadesgame.gameevent.AbstractGameEvent
import moe.caa.fabric.hadesgame.handler.AllowDamageHandler
import moe.caa.fabric.hadesgame.handler.DeathHandler
import moe.caa.fabric.hadesgame.handler.JoinLeaveHandler
import moe.caa.fabric.hadesgame.handler.ScoreboardHandler
import moe.caa.fabric.hadesgame.stage.AbstractStage
import moe.caa.fabric.hadesgame.stage.InitStage
import moe.caa.fabric.hadesgame.util.ThreadExecutorDispatcher
import net.minecraft.server.MinecraftServer
import net.minecraft.world.GameRules
import org.slf4j.Logger
import kotlin.math.max

object GameCore {
    lateinit var server: MinecraftServer
    lateinit var logger: Logger
    lateinit var coroutineScope: CoroutineScope

    var currentStage: AbstractStage = InitStage

    fun setup(logger: Logger, server: MinecraftServer) {
        this.logger = logger
        this.server = server
        this.coroutineScope = CoroutineScope(SupervisorJob() + ThreadExecutorDispatcher(server))

        logger.info("正在加载 阴间游戏V3...")

        ScoreboardHandler.setup()
        AllowDamageHandler.setup()
        JoinLeaveHandler.setup()
        DeathHandler.setup()

        AbstractStage::class.sealedSubclasses.map { it.objectInstance!! }.forEach { it.initStage() }

        // 原先直接初始化事件，改为带检测与统计
        logger.info("开始加载游戏事件...")
        val eventClasses = AbstractGameEvent::class.sealedSubclasses
        val successEvents = mutableListOf<String>()
        val failedEvents = mutableListOf<String>()

        for (kClass in eventClasses) {
            val instance = kClass.objectInstance
            if (instance == null) {
                val n = kClass.simpleName ?: kClass.qualifiedName ?: "UnknownEvent"
                logger.warn("事件 $n 没有 object 实例，跳过")
                failedEvents += n
                continue
            }
            val name = instance.javaClass.simpleName
            runCatching { instance.initEvent() }
                .onSuccess {
                    successEvents += name
                    logger.info("事件 $name 加载成功")
                }
                .onFailure {
                    failedEvents += name
                    logger.error("事件 $name 加载失败", it)
                }
        }

        logger.info(
            "事件加载结果: 成功 ${successEvents.size} 个, 失败 ${failedEvents.size} 个; " +
                    "成功=[${successEvents.joinToString()}]" +
                    if (failedEvents.isNotEmpty()) ", 失败=[${failedEvents.joinToString()}]" else ""
        )

        coroutineScope.launch {
            currentStage.startStage()
            delay(50)
            while (isActive) {
                runCatching {
                    val startTimeMills = System.currentTimeMillis()
                    tickInPrimaryThread()
                    val endTimeMills = System.currentTimeMillis()
                    val keepTimeMills = endTimeMills - startTimeMills
                    delay(max(0, 50 - keepTimeMills))
                }.onFailure {
                    if (it is CancellationException) throw it
                    logger.error("game loop error", it)
                }
            }
        }

        server.overworld.gameRules.get(GameRules.DO_IMMEDIATE_RESPAWN).set(true, server)
    }

    private suspend fun tickInPrimaryThread() {
        currentStage.tickStage()
        if (currentStage.shouldEndStage()) {
            currentStage.endStage()
            logger.info("阶段 ${currentStage.stageName} 已结束")
            currentStage = currentStage.nextStage
            currentStage.startStage()
            logger.info("切换到阶段 ${currentStage.stageName}")
        }
    }

    fun stop() {
        if (::coroutineScope.isInitialized) {
            coroutineScope.cancel()
        }
    }
}
