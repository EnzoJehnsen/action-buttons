package com.action

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.Project
import java.awt.BorderLayout
import java.awt.Component
import java.awt.Container
import java.awt.Window
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.RootPaneContainer

/**
 * Installs user-configured buttons into the *specific* container the user picked.
 *
 * Resolution order per config:
 *   1. The exact instance the user picked (identity via [PickedTargetRegistry]).
 *   2. Class-name fallback — only if there is EXACTLY ONE match in the UI.
 *      Otherwise the config is skipped (ambiguous).
 */
object ButtonInstaller {

    private val LOG = Logger.getInstance(ButtonInstaller::class.java)
    const val BUTTON_NAME_PREFIX = "actionBtn-"

    fun refresh(project: Project) {
        val service = ApplicationManager.getApplication()
            .getService(ActionButtonsService::class.java) ?: return
        val configs = service.getButtons()
        val roots = findRoots()

        for (root in roots) removeOurButtons(root)

        if (configs.isEmpty()) return

        for (config in configs) {
            val target = resolveTarget(config, roots) ?: continue
            try {
                addButtonToContainer(target, createButton(config, project))
            } catch (e: Exception) {
                LOG.warn("Failed to add button to ${target.javaClass.name}", e)
            }
        }
    }

    private fun resolveTarget(config: ActionButtonConfig, roots: List<Component>): Container? {
        val picked = PickedTargetRegistry.get(config.id)
        if (picked != null) {
            if (isAttached(picked, roots)) {
                var c: Component? = picked
                while (c != null) {
                    if (c is Container) return c
                    c = c.parent
                }
            } else {
                PickedTargetRegistry.clear(config.id)
            }
        }

        if (config.targetClassName.isBlank()) return null
        val className = config.targetClassName.trim()
        val matches = mutableListOf<Component>()
        for (root in roots) matches.addAll(findAllByClass(root, className))

        return when (matches.size) {
            0 -> null
            1 -> matches[0] as? Container
            else -> {
                LOG.info(
                    "Ambiguous class-name target for '${config.label}': ${matches.size} " +
                        "components of $className. Use 'Pick & Add' to target a specific one."
                )
                null
            }
        }
    }

    private fun isAttached(c: Component, roots: List<Component>): Boolean {
        var x: Component? = c
        while (x != null) {
            for (root in roots) if (x === root) return true
            x = x.parent
        }
        return false
    }

    fun ancestorsOf(component: Component): List<Component> {
        val result = mutableListOf<Component>()
        var c: Component? = component
        while (c != null) {
            result.add(c)
            c = c.parent
        }
        return result
    }

    private fun createButton(config: ActionButtonConfig, project: Project): JButton {
        val btn = JButton(config.label)
        btn.name = "$BUTTON_NAME_PREFIX${config.id}"
        btn.toolTipText = when {
            config.type == ButtonTypes.ACTION && config.actionId.isNotBlank() -> "Action: ${config.actionId}"
            config.command.isNotBlank() -> config.command
            else -> config.label
        }
        btn.isFocusable = false
        btn.addActionListener {
            when (config.type) {
                ButtonTypes.ACTION -> ActionExecutor.run(config.actionId, project)
                else -> CommandExecutor.run(config.command)
            }
        }
        return btn
    }

    private fun addButtonToContainer(container: Container, button: JButton) {
        when (container.layout) {
            is BorderLayout -> container.add(button, BorderLayout.EAST)
            else -> container.add(button)
        }
        (container as? JComponent)?.revalidate()
        (container as? JComponent)?.repaint()
    }

    private fun findRoots(): List<Component> {
        val roots = mutableListOf<Component>()
        try {
            for (w in Window.getWindows()) {
                if (w is RootPaneContainer && w.isVisible) roots.add(w.contentPane)
            }
        } catch (e: Exception) {
            LOG.warn("Failed to enumerate windows", e)
        }
        return roots.distinct()
    }

    private fun removeOurButtons(root: Component) {
        if (root is Container) {
            for (child in root.components.toList()) {
                if (child.name?.startsWith(BUTTON_NAME_PREFIX) == true) {
                    try { root.remove(child) } catch (_: Throwable) {}
                } else {
                    removeOurButtons(child)
                }
            }
        }
    }

    private fun findAllByClass(root: Component, target: String): List<Component> {
        val result = mutableListOf<Component>()
        fun walk(c: Component) {
            if (matchesClass(c, target)) result.add(c)
            if (c is Container) for (child in c.components) walk(child)
        }
        walk(root)
        return result
    }

    private fun matchesClass(c: Component, target: String): Boolean {
        var cls: Class<*>? = c.javaClass
        while (cls != null) {
            if (cls.name == target) return true
            cls = cls.superclass
        }
        return false
    }
}
