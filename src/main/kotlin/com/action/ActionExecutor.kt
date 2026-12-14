package com.action

import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.impl.SimpleDataContext
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.Project

/**
 * Invokes an IntelliJ IDE action by its id (like a keyboard shortcut would),
 * programmatically against the given project's data context.
 *
 * Action ids can be copied from Settings → Keymap (right-click → Copy Action ID),
 * or from anywhere in the IDE source that uses ActionManager.getAction("...").
 */
object ActionExecutor {

    private val LOG = Logger.getInstance(ActionExecutor::class.java)

    fun run(actionId: String, project: Project) {
        if (actionId.isBlank()) {
            LOG.warn("Action id is blank, nothing to run")
            return
        }
        val action = ActionManager.getInstance().getAction(actionId)
        if (action == null) {
            LOG.warn("Action not found: $actionId")
            return
        }
        ApplicationManager.getApplication().invokeLater {
            try {
                val dataContext = SimpleDataContext.getProjectContext(project)
                val event = AnActionEvent.createFromAnAction(
                    action, null, "action-buttons", dataContext
                )
                action.actionPerformed(event)
            } catch (e: Exception) {
                LOG.error("Failed to invoke action: $actionId", e)
            }
        }
    }
}
