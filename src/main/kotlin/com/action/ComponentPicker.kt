package com.action

import java.awt.AWTEvent
import java.awt.Component
import java.awt.Toolkit
import java.awt.event.AWTEventListener
import java.awt.event.MouseEvent
import javax.swing.SwingUtilities

/**
 * Installs a global AWT listener that captures the next mouse press anywhere in
 * the IDE and reports the clicked Component back to the caller.
 */
class ComponentPicker(private val onPicked: (Component) -> Unit) {

    private var listener: AWTEventListener? = null

    fun start() {
        val toolkit = Toolkit.getDefaultToolkit()
        val l = AWTEventListener { event: AWTEvent ->
            if (event is MouseEvent && event.id == MouseEvent.MOUSE_PRESSED) {
                val comp = event.component ?: return@AWTEventListener
                stop()
                try { event.consume() } catch (_: Throwable) {}
                SwingUtilities.invokeLater { onPicked(comp) }
            }
        }
        listener = l
        toolkit.addAWTEventListener(l, AWTEvent.MOUSE_EVENT_MASK)
    }

    fun stop() {
        listener?.let {
            try { Toolkit.getDefaultToolkit().removeAWTEventListener(it) } catch (_: Throwable) {}
        }
        listener = null
    }
}
