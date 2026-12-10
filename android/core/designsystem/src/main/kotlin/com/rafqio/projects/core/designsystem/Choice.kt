package com.rafqio.projects.core.designsystem

data class Choice<out T>(
    val value: T,
    val label: String,
)
