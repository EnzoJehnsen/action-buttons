package com.action

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.ComboBox
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.openapi.ui.Messages
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.FormBuilder
import com.intellij.util.ui.JBUI
import java.awt.BorderLayout
import java.awt.CardLayout
import java.awt.Component
import java.lang.ref.WeakReference
import java.util.UUID
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JPanel

/**
 * Add / edit dialog for a single ActionButtonConfig.
 *
 * The picked *instance* is kept in [pickedRef] and registered into
 * [PickedTargetRegistry] when the caller invokes [registerPickedComponent]
 * after a successful OK — that is what makes the install target the exact
 * component the user clicked, instead of every sibling of the same class.
 */
class EditButtonDialog(
    private val project: Project,
    private val existing: ActionButtonConfig?,
    prefilledTarget: String? = null,
    prefilledComponent: Component? = null
) : DialogWrapper(project) {

    private val labelField = JBTextField(existing?.label ?: "Button")
    private val commandField = JBTextField(existing?.command ?: "")
    private val actionIdField = JBTextField(existing?.actionId ?: "")
    private val targetField = JBTextField(prefilledTarget ?: existing?.targetClassName ?: "")
    private val id: String = existing?.id ?: UUID.randomUUID().toString()

    private val typeCombo = ComboBox(arrayOf("Command", "IDE Action")).apply {
        selectedIndex = if (existing?.type == ButtonTypes.ACTION) 1 else 0
    }

    private val commandCard = JPanel(BorderLayout()).apply {
        add(commandField, BorderLayout.CENTER)
    }
    private val actionCard = JPanel(BorderLayout()).apply {
        add(actionIdField, BorderLayout.CENTER)
    }
    private val fieldsCard = JPanel(CardLayout()).apply {
        add(commandCard, ButtonTypes.COMMAND)
        add(actionCard, ButtonTypes.ACTION)
        preferredSize = java.awt.Dimension(400, 28)
    }

    private var pickedRef: WeakReference<Component>? =
        prefilledComponent?.let { WeakReference(it) }

    init {
        title = if (existing == null) "Add Button" else "Edit Button"
        typeCombo.addActionListener { updateCard() }
        init()
        updateCard()
    }

    private fun updateCard() {
        val card = if (typeCombo.selectedIndex == 1) ButtonTypes.ACTION else ButtonTypes.COMMAND
        (fieldsCard.layout as CardLayout).show(fieldsCard, card)
        commandField.isEnabled = card == ButtonTypes.COMMAND
        actionIdField.isEnabled = card == ButtonTypes.ACTION
    }

    override fun createCenterPanel(): JComponent {
        val pickButton = JButton("Pick target from UI...").apply {
            addActionListener { pickFromUi() }
        }

        val form = FormBuilder.createFormBuilder()
            .addLabeledComponent(JBLabel("Label:"), labelField, 1, false)
            .addLabeledComponent(JBLabel("Type:"), typeCombo, 1, false)
            .addLabeledComponent(JBLabel("Command:"), fieldsCard, 1, false)
            .addComponentToRightColumn(
                JBLabel(
                    "<html><i>Command: shell command (e.g. <code>echo hi</code>). " +
                        "IDE Action: action id (e.g. <code>Copy</code>, <code>ReformatCode</code>).</i></html>"
                ),
                1
            )
            .addLabeledComponent(JBLabel("Target class:"), targetField, 1, false)
            .addComponentToRightColumn(pickButton, 1)
            .addComponentToRightColumn(
                JBLabel(
                    "<html><i>Use <b>Pick target from UI...</b> if you want to change " +
                        "the panel the button attaches to.</i></html>"
                ),
                1
            )
            .addComponentFillVertically(JPanel(), 0)
            .panel

        form.border = JBUI.Borders.empty(8)
        return JPanel(BorderLayout()).apply { add(form, BorderLayout.CENTER) }
    }

    override fun getPreferredFocusedComponent(): JComponent = labelField

    fun getConfig(): ActionButtonConfig = ActionButtonConfig(
        id = id,
        label = labelField.text.ifBlank { "Button" },
        type = if (typeCombo.selectedIndex == 1) ButtonTypes.ACTION else ButtonTypes.COMMAND,
        command = commandField.text.trim(),
        actionId = actionIdField.text.trim(),
        targetClassName = targetField.text.trim()
    )

    /**
     * Registers the currently-selected concrete component (from [prefilledComponent]
     * or one re-picked inside the dialog) so [ButtonInstaller] can target it
     * by identity.
     */
    fun registerPickedComponent() {
        val c = pickedRef?.get() ?: return
        PickedTargetRegistry.register(id, c)
    }

    private fun pickFromUi() {
        window?.isVisible = false
        val picker = ComponentPicker { component ->
            ApplicationManager.getApplication().invokeLater {
                showAncestorPicker(component)
                window?.isVisible = true
                window?.toFront()
            }
        }
        picker.start()
    }

    private fun showAncestorPicker(component: Component) {
        val ancestors = ButtonInstaller.ancestorsOf(component)
        if (ancestors.isEmpty()) return

        val labels = ancestors.map { describe(it) }.toTypedArray()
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
        targetField.text = target.javaClass.name
        pickedRef = WeakReference(target)
    }

    private fun describe(c: Component): String {
        val name = c.javaClass.name
        val simple = name.substringAfterLast('.')
        val parentHint = (c as? JComponent)?.name?.let { " [$it]" } ?: ""
        return "$simple  ($name)$parentHint"
    }
}
