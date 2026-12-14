package com.action

import java.util.UUID

object ButtonTypes {
    const val COMMAND = "command"
    const val ACTION = "action"
}

/**
 * Persistent user-facing config.
 *
 * The concrete Swing component the user picked is NOT stored here (a live
 * instance can't be serialised) — it lives in the session-only
 * [PickedTargetRegistry] keyed by [id].
 *
 * [type] is either [ButtonTypes.COMMAND] (shell command) or [ButtonTypes.ACTION]
 * (invoke an IntelliJ IDE action by id). [command] and [actionId] are the two
 * payloads used depending on [type].
 */
data class ActionButtonConfig(
    var id: String = UUID.randomUUID().toString(),
    var label: String = "Button",
    var type: String = ButtonTypes.COMMAND,
    var command: String = "",
    var actionId: String = "",
    var targetClassName: String = ""
)
