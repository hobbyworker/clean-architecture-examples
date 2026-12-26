pragma ComponentBehavior: Bound

import QtQuick
import QtQuick.Controls
import QtQuick.Layouts

ApplicationWindow {
    id: window

    required property QtObject viewModel
    required property QtObject actions

    visible: true
    width: 480
    height: 640
    title: names.title

    // Coming to the front is when the list may be behind the other devices.
    onActiveChanged: if (active) actions.sync()

    Names { id: names }

    header: ToolBar {
        // The sync button is a desktop's stand-in for pulling the list down.
        RowLayout {
            anchors { fill: parent; leftMargin: 18; rightMargin: 18 }
            Item { Layout.fillWidth: true }
            BusyIndicator {
                Layout.preferredWidth: 24
                Layout.preferredHeight: 24
                visible: window.viewModel.isSyncing
            }
            ToolButton { text: names.sync; onClicked: window.actions.sync() }
        }
    }

    ColumnLayout {
        anchors { fill: parent; leftMargin: 18; rightMargin: 18; topMargin: 12; bottomMargin: 18 }
        spacing: 12

        RowLayout {
            spacing: 8
            TextField {
                Layout.fillWidth: true
                focus: true
                placeholderText: names.newTodo
                Accessible.name: names.newTodo
                text: window.viewModel.newTitle
                // Not onTextEdited, which only keys send: a screen reader's tools can write the text too.
                onTextChanged: window.viewModel.newTitle = text
                onAccepted: window.actions.add()
            }
            Button { text: names.add; highlighted: true; onClicked: window.actions.add() }
        }

        ListView {
            Layout.fillWidth: true
            Layout.fillHeight: true
            clip: true
            spacing: 6
            model: window.viewModel.rows
            ScrollBar.vertical: ScrollBar {}
            Accessible.role: Accessible.List

            delegate: RowLayout {
                id: row

                required property string todoId
                required property string title
                required property bool isDone

                width: ListView.view.width
                spacing: 6
                // A row reads as its title to a screen reader.
                Accessible.role: Accessible.ListItem
                Accessible.name: title

                // A circle that is ticked when the to-do is done, named for what pressing it does.
                RoundButton {
                    text: row.isDone ? "✓" : ""
                    Accessible.name: row.isDone ? names.markNotDone : names.markDone
                    onClicked: window.actions.toggleDone(row.todoId, row.isDone)
                }
                Label {
                    Layout.fillWidth: true
                    text: row.title
                    textFormat: Text.PlainText
                    elide: Text.ElideRight
                    font.strikeout: row.isDone
                    opacity: row.isDone ? 0.6 : 1
                }
                ToolButton { text: names.rename; onClicked: renameDialog.show(row.todoId, row.title) }
                ToolButton { text: names.remove; onClicked: window.actions.delete(row.todoId) }
            }
        }

        // A sync that cannot reach the server is a state, said quietly under the list, not a dialog.
        Label {
            Layout.fillWidth: true
            visible: window.viewModel.isOffline
            text: names.offline
            wrapMode: Text.Wrap
            font.pointSize: 9
            opacity: 0.7
        }
    }

    Dialog {
        id: renameDialog

        property string todoId

        function show(todoId: string, title: string) {
            renameDialog.todoId = todoId
            newName.text = title
            open()
            newName.selectAll()
            newName.forceActiveFocus()
        }

        anchors.centerIn: parent
        width: 320
        modal: true
        title: names.rename
        onAccepted: window.actions.rename(todoId, newName.text)

        TextField {
            id: newName
            width: parent.width
            Accessible.name: names.newTodo
            onAccepted: renameDialog.accept()
        }
        footer: DialogButtonBox {
            Button { text: names.cancel; DialogButtonBox.buttonRole: DialogButtonBox.RejectRole }
            Button { text: names.save; highlighted: true; DialogButtonBox.buttonRole: DialogButtonBox.AcceptRole }
        }
    }

    Dialog {
        id: problemDialog

        anchors.centerIn: parent
        width: 320
        modal: true
        onClosed: window.actions.dismissProblem()

        Label { id: problemText; width: parent.width; wrapMode: Text.Wrap }
        footer: DialogButtonBox {
            Button { text: names.ok; highlighted: true; DialogButtonBox.buttonRole: DialogButtonBox.AcceptRole }
        }
    }

    Connections {
        target: window.viewModel
        function onProblemChanged() {
            if (window.viewModel.problem === "") return
            problemText.text = names.problems[window.viewModel.problem]
            problemDialog.open()
        }
    }
}
