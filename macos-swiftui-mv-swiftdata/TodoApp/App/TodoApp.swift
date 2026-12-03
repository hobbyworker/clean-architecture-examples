import SwiftUI

@main
struct TodoApp: App {
    private let container = AppContainer.live()

    var body: some Scene {
        // One window: the app is one list. Closing the window quits the app.
        Window(Names.title, id: "todos") {
            TodoListView()
                .environment(container.todoListModel)
        }
        .defaultSize(width: 420, height: 560)
    }
}
