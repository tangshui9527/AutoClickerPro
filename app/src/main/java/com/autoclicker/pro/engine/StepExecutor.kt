package com.autoclicker.pro.engine

import com.autoclicker.pro.model.*
import com.autoclicker.pro.service.GestureService
import kotlinx.coroutines.*

class StepExecutor {

    val steps = mutableListOf<Step>()
    var loopCount = 0 // 0 = infinite
    var loopInterval = 0L
    var isRunning = false
        private set
    var currentLoop = 0
        private set
    var onStepExecuted: ((Int, Step) -> Unit)? = null
    var onComplete: (() -> Unit)? = null

    private var job: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var ruleName = "新规则"

    fun loadRule(rule: Rule) {
        stop()
        steps.clear()
        steps.addAll(rule.steps)
        loopCount = rule.loopCount
        loopInterval = rule.loopInterval
        ruleName = rule.name
    }

    fun toRule(existingId: String? = null): Rule {
        return Rule(
            id = existingId ?: java.util.UUID.randomUUID().toString(),
            name = ruleName,
            loopCount = loopCount,
            loopInterval = loopInterval,
            steps = steps.toMutableList()
        )
    }

    fun addClickStep(): Step {
        val step = Step(type = StepType.CLICK)
        steps.add(step)
        return step
    }

    fun addClickAt(x: Float, y: Float): Step {
        val step = Step(type = StepType.CLICK, params = StepParams(x = x, y = y))
        steps.add(step)
        return step
    }

    fun addSwipeStep(x1: Float = 540f, y1: Float = 800f, x2: Float = 540f, y2: Float = 1200f): Step {
        val step = Step(type = StepType.SWIPE, params = StepParams(x = x1, y = y1, x2 = x2, y2 = y2))
        steps.add(step)
        return step
    }

    fun addStep(type: StepType): Step {
        val params = when (type) {
            StepType.LONG_PRESS -> StepParams(duration = 500L)
            else -> StepParams()
        }
        val step = Step(type = type, params = params)
        steps.add(step)
        return step
    }

    fun removeLastStep(): Step? {
        return if (steps.isNotEmpty()) steps.removeAt(steps.lastIndex) else null
    }

    fun start() {
        if (steps.isEmpty() || isRunning) return
        isRunning = true
        currentLoop = 0
        job = scope.launch { executeLoop() }
    }

    fun stop() {
        isRunning = false
        job?.cancel()
        job = null
    }

    private suspend fun executeLoop() {
        val totalLoops = if (loopCount <= 0) Int.MAX_VALUE else loopCount
        while (isRunning && currentLoop < totalLoops) {
            currentLoop++
            for ((idx, step) in steps.withIndex()) {
                if (!isRunning) return
                onStepExecuted?.invoke(idx, step)
                executeStep(step)
                val wait = randomInRange(step.params.waitMin, step.params.waitMax)
                delay(wait)
            }
            if (loopInterval > 0 && isRunning) delay(loopInterval)
        }
        isRunning = false
        onComplete?.invoke()
    }

    private suspend fun executeStep(step: Step) {
        val service = GestureService.instance ?: return
        val p = step.params
        repeat(p.count) { i ->
            if (!isRunning) return
            when (step.type) {
                StepType.CLICK -> service.click(p.x, p.y, p.duration)
                StepType.LONG_PRESS -> service.longPress(p.x, p.y, p.duration)
                StepType.SWIPE -> service.swipe(p.x, p.y, p.x2, p.y2, p.swipeDuration)
                StepType.BACK -> service.pressBack()
                StepType.HOME -> service.pressHome()
            }
            if (i < p.count - 1) delay(50)
        }
    }

    private fun randomInRange(min: Long, max: Long): Long {
        return if (min >= max) min else (min..max).random()
    }
}
