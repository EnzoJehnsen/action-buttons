package com.action

import com.intellij.openapi.diagnostic.Logger
import java.io.File

/**
 * Runs arbitrary shell commands in a background thread.
 */
object CommandExecutor {

    private val LOG = Logger.getInstance(CommandExecutor::class.java)

    fun run(command: String, workingDir: File? = null) {
        if (command.isBlank()) {
            LOG.warn("Command is blank, nothing to run")
            return
        }
        Thread {
            try {
                val isWindows = System.getProperty("os.name").lowercase().contains("windows")
                val pb = if (isWindows) ProcessBuilder("cmd.exe", "/c", command)
                else ProcessBuilder("sh", "-c", command)

                if (workingDir != null && workingDir.isDirectory) pb.directory(workingDir)
                val process = pb.start()

                Thread {
                    process.inputStream.bufferedReader().useLines { lines ->
                        lines.forEach { LOG.info("[out] $it") }
                    }
                }.apply { isDaemon = true }.start()

                Thread {
                    process.errorStream.bufferedReader().useLines { lines ->
                        lines.forEach { LOG.warn("[err] $it") }
                    }
                }.apply { isDaemon = true }.start()

                process.waitFor()
                LOG.info("Command finished with exit code ${process.exitValue()}: $command")
            } catch (e: Exception) {
                LOG.error("Failed to run command: $command", e)
            }
        }.apply { isDaemon = true; name = "ActionButtons-CommandRunner" }.start()
    }
}
