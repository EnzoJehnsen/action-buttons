package com.action

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.StartupActivity
import java.util.Timer
import java.util.TimerTask

/**
 * After a project opens, wait a couple of seconds for tool windows and stripes
 * to finish building, then install whatever buttons the user has configured.
 *
 * Note: picked-instance references do NOT survive an IDE restart (they live in
 * [PickedTargetRegistry]). After a restart, picked buttons will only be
 * reinstalled if the target class resolves to exactly one match, or once the
 * user re-picks via "Pick & Add".
 */
class ActionButtonsStartupActivity : StartupActivity.DumbAware {

    override fun runActivity(project: Project) {
        Timer("ActionButtons-Startup", true).schedule(object : TimerTask() {
            override fun run() {
                ApplicationManager.getApplication().invokeLater {
                    try {
                        ButtonInstaller.refresh(project)
                    } catch (_: Throwable) {
                    }
                }
            }
        }, 3000L)
    }
}
