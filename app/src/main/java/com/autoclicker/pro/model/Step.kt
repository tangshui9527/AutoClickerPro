package com.autoclicker.pro.model

import java.util.UUID

enum class StepType { CLICK, LONG_PRESS, SWIPE, BACK, HOME }

data class StepParams(
    var x: Float = 540f,
    var y: Float = 960f,
    var x2: Float = 540f,
    var y2: Float = 1200f,
    var duration: Long = 50L,
    var waitMin: Long = 500L,
    var waitMax: Long = 800L,
    var count: Int = 1,
    var swipeDuration: Long = 300L
)

data class Step(
    val id: String = UUID.randomUUID().toString(),
    val type: StepType = StepType.CLICK,
    val params: StepParams = StepParams(),
    var remark: String = ""
)

data class Rule(
    val id: String = UUID.randomUUID().toString(),
    var name: String = "新规则",
    var loopCount: Int = 0, // 0 = infinite
    var loopInterval: Long = 0L,
    val steps: MutableList<Step> = mutableListOf()
)
