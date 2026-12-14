<idea-plugin>
    <id>action-buttons-main</id>
    <name>Action Buttons</name>
    <version>1.0.0</version>
    <vendor>EnzoJehnsen</vendor>

    <description><![CDATA[
        <p>A tool window that lets you define custom buttons and install them
        into a specific Swing component in the IDE UI (tool window stripes,
        sidebars, panels, etc.).</p>
        <p>Each button is either a <b>shell command</b> or an <b>IDE action</b>
        (any action id, like the ones used for keyboard shortcuts). Use
        <b>Pick &amp; Add</b> to click a component in the IDE, choose the panel
        it should attach to, then set the label and command.</p>
    ]]></description>

    <depends>com.intellij.modules.platform</depends>

    <extensions defaultExtensionNs="com.intellij">
        <toolWindow
            id="Action Buttons"
            anchor="right"
            icon="AllIcons.Toolwindows.ToolWindowMessages"
            factoryClass="com.action.ActionButtonsToolWindowFactory"/>

        <postStartupActivity implementation="com.action.ActionButtonsStartupActivity"/>
    </extensions>
</idea-plugin>
