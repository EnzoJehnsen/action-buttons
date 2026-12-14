package com.action

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.Messages
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.table.JBTable
import com.intellij.util.ui.JBUI
import java.awt.BorderLayout
import java.awt.Component
import java.awt.FlowLayout
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.util.UUID
import javax.swing.JButton
import javax.swing.JPanel
import javax.swing.ListSelectionModel
import javax.swing.table.AbstractTableModel

/**
 * The main tool window content.
 */
class ActionButtonsPanel(private val project: Project) : JPanel(BorderLayout()) {

    private val service: ActionButtonsService =
        ApplicationManager.getApplication().getService(ActionButtonsService::class.java)

    private val model = ActionButtonTableModel()
    private val table = JBTable(model).apply {
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION)
        autoResizeMode = JBTable.AUTO_RESIZE_LAST_COLUMN
        setShowGrid(false)
        intercellSpacing = java.awt.Dimension(0, 0)
        rowHeight = 24
    }

    init {
        border = JBUI.Borders.empty(6)
        add(createInstructions(), BorderLayout.NORTH)
        add(JBScrollPane(table), BorderLayout.CENTER)
        add(createControls(), BorderLayout.SOUTH)

        table.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (e.clickCount == 2) onEdit()
            }
        })

        reload()
    }

    private fun createInstructions(): JPanel {
        val html = """
            <html>
            <div style='width:340px;padding:4px'>
            <b>How to use</b><br>
            1. Click <b>Pick &amp; Add</b>.<br>
            2. Click on any component in the IDE (a tool window stripe, sidebar, panel, etc.).<br>
            3. In the popup, select the <b>panel</b> where the button should appear.<br>
            4. Give the button a label and either:<br>
            &nbsp;&nbsp;&nbsp;&bull; <b>Command</b> &ndash; a shell command (e.g. <code>echo hi</code>), or<br>
            &nbsp;&nbsp;&nbsp;&bull; <b>IDE Action</b> &ndash; an action id (e.g. <code>Copy</code>, <code>ReformatCode</code>).<br>
            5. The button is installed into the chosen panel immediately.<br>
            <br>
            <i>Tip: action ids can be copied from <b>Settings &rarr; Keymap</b>
            (right-click an action &rarr; Copy Action ID).</i>
            </div>
            </html>
        """.trimIndent()
        return JPanel(BorderLayout()).apply {
            border = JBUI.Borders.emptyBottom(6)
            add(JBLabel(html), BorderLayout.CENTER)
        }
    }

    private fun createControls(): JPanel {
        val panel = JPanel(FlowLayout(FlowLayout.LEFT, 4, 4))
        panel.add(JButton("Pick & Add").apply {
            toolTipText = "Pick a panel in the IDE and attach a button to it"
            addActionListener { onPickAndAdd() }
        })
        panel.add(JButton("Edit").apply {
            addActionListener { onEdit() }
        })
        panel.add(JButton("Remove").apply {
            addActionListener { onRemove() }
        })
        panel.add(JButton("Run").apply {
            toolTipText = "Run the selected button's command / action"
            addActionListener { onRun() }
        })
        return panel
    }

    private fun reload() {
        model.setItems(service.getButtons())
    }

    private fun selected(): ActionButtonConfig? {
        val row = table.selectedRow
        return if (row < 0) null else model.items.getOrNull(row)
    }

    private fun onPickAndAdd() {
        ApplicationManager.getApplication().invokeLater {
            val picker = ComponentPicker { component ->
                ApplicationManager.getApplication().invokeLater {
                    pickTargetThenCreate(component)
                }
            }
            picker.start()
        }
    }

    private fun pickTargetThenCreate(component: Component) {
        val ancestors = ButtonInstaller.ancestorsOf(component)
        if (ancestors.isEmpty()) return

        val labels = ancestors.map {
            val name = it.javaClass.name
            "${name.substringAfterLast('.')}  ($name)"
        }.toTypedArray()

        val chosenIndex = Messages.showChooseDialog(
            project,
            "Choose the specific component to attach the button to:",
            "Pick Target",
            null,
            labels,
            labels.first()
        )
        if (chosenIndex < 0 || chosenIndex >= ancestors.size) return
        val target = ancestors[chosenIndex]

        val dialog = EditButtonDialog(
            project,
            ActionButtonConfig(id = UUID.randomUUID().toString()),
            prefilledTarget = target.javaClass.name,
            prefilledComponent = target
        )
        if (dialog.showAndGet()) {
            val config = dialog.getConfig()
            dialog.registerPickedComponent()
            service.addButton(config)
            reload()
            ButtonInstaller.refresh(project)
        }
    }

    private fun onEdit() {
        val sel = selected() ?: return
        val existingPicked = PickedTargetRegistry.get(sel.id)
        val dialog = EditButtonDialog(project, sel, prefilledComponent = existingPicked)
        if (dialog.showAndGet()) {
            val config = dialog.getConfig()
            dialog.registerPickedComponent()
            service.updateButton(config)
            reload()
            ButtonInstaller.refresh(project)
        }
    }

    private fun onRemove() {
        val sel = selected() ?: return
        service.removeButton(sel.id)
        reload()
        ButtonInstaller.refresh(project)
    }

    private fun onRun() {
        val sel = selected() ?: return
        when (sel.type) {
            ButtonTypes.ACTION -> {
                if (sel.actionId.isBlank()) {
                    Messages.showInfoMessage(project, "This button has no action id set.", "Run")
                    return
                }
                ActionExecutor.run(sel.actionId, project)
            }
            else -> {
                if (sel.command.isBlank()) {
                    Messages.showInfoMessage(project, "This button has no command set.", "Run")
                    return
                }
                CommandExecutor.run(sel.command)
            }
        }
    }

    private class ActionButtonTableModel : AbstractTableModel() {
        private val columns = arrayOf("Label", "Type", "Payload", "Target class")
        var items: List<ActionButtonConfig> = emptyList()
            private set

        fun setItems(newItems: List<ActionButtonConfig>) {
            items = newItems
            fireTableDataChanged()
        }

        override fun getRowCount(): Int = items.size
        override fun getColumnCount(): Int = columns.size
        override fun getColumnName(column: Int): String = columns[column]

        override fun getValueAt(rowIndex: Int, columnIndex: Int): Any {
            val item = items[rowIndex]
            return when (columnIndex) {
                0 -> item.label
                1 -> if (item.type == ButtonTypes.ACTION) "Action" else "Command"
                2 -> if (item.type == ButtonTypes.ACTION) item.actionId else item.command
                else -> item.targetClassName
            }
        }
    }
}
