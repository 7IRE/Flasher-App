package com.its7ire.flasher.domain

/**
 * Abstraction over foreground-service commands so ViewModels and future Tiles/Widgets
 * remain decoupled from Android Context lifecycle calls.
 */
interface FlasherController {
    fun start(mode: FlashMode, autoOffMs: Long? = null)
    fun updateMode(mode: FlashMode)
    fun stop()
}
