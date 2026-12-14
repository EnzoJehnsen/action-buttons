package com.action

import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.util.xmlb.XmlSerializerUtil
import com.intellij.util.xmlb.annotations.XCollection

/**
 * Application-level persistent service storing user-defined buttons.
 * No build.gradle.kts changes are needed - it uses only platform APIs.
 */
@Service(Service.Level.APP)
@State(
    name = "ActionButtonsSettings",
    storages = [Storage("actionButtons.xml")]
)
class ActionButtonsService : PersistentStateComponent<ActionButtonsService.State> {

    data class State(
        @XCollection(style = XCollection.Style.v2, elementName = "button")
        var buttons: MutableList<ActionButtonConfig> = mutableListOf()
    )

    private var myState = State()

    override fun getState(): State = myState

    override fun loadState(state: State) {
        XmlSerializerUtil.copyBean(state, myState)
    }

    fun getButtons(): List<ActionButtonConfig> = myState.buttons.toList()

    fun addButton(config: ActionButtonConfig) {
        myState.buttons.add(config)
    }

    fun updateButton(config: ActionButtonConfig) {
        val idx = myState.buttons.indexOfFirst { it.id == config.id }
        if (idx >= 0) myState.buttons[idx] = config else myState.buttons.add(config)
    }

    fun removeButton(id: String) {
        myState.buttons.removeIf { it.id == id }
        PickedTargetRegistry.clear(id)
    }
}
