package com.action

import java.awt.Component
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap

/**
 * Session-only registry mapping a config id to the exact Swing component the
 * user picked. Not persisted; see [ActionButtonConfig].
 */
object PickedTargetRegistry {

    private val refs = ConcurrentHashMap<String, WeakReference<Component>>()

    fun register(configId: String, component: Component) {
        refs[configId] = WeakReference(component)
    }

    fun get(configId: String): Component? = refs[configId]?.get()

    fun clear(configId: String) {
        refs.remove(configId)
    }
}
