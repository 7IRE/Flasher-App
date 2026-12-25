package com.its7ire.flasher

import com.its7ire.flasher.domain.FlashMode
import com.its7ire.flasher.domain.FlasherController

class FakeFlasherController : FlasherController {
    sealed interface Command {
        data class Start(val mode: FlashMode, val autoOffMs: Long?) : Command
        data class UpdateMode(val mode: FlashMode) : Command
        data object Stop : Command
    }

    val commands = mutableListOf<Command>()

    override fun start(mode: FlashMode, autoOffMs: Long?) {
        commands.add(Command.Start(mode, autoOffMs))
    }

    override fun updateMode(mode: FlashMode) {
        commands.add(Command.UpdateMode(mode))
    }

    override fun stop() {
        commands.add(Command.Stop)
    }
}
