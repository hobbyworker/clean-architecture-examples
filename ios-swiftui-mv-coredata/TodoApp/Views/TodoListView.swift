import SwiftUI
import Presentation

/// The to-do list. It reads the app's `TodoListModel` from the environment and keeps only its own state:
/// what is being typed, which to-do is being renamed, and which failure to show.
struct TodoListView: View {
    @Environment(TodoListModel.self) private var model
    @Environment(\.scenePhase) private var scenePhase
    @State private var newTitle = ""
    @State private var renaming: TodoListModel.Item?
    @State private var newName = ""
    @State private var failure: TodoListModel.Failure?

    var body: some View {
        NavigationStack {
            List {
                Section {
                    HStack {
                        TextField(Names.newTodo, text: $newTitle)
                            .submitLabel(.done)
                            .onSubmit(add)
                        Button(Names.add, action: add)
                    }
                }
                Section {
                    ForEach(model.items) { item in
                        HStack {
                            Button {
                                perform { try await model.toggleDone(item) }
                            } label: {
                                Image(systemName: item.isDone ? "checkmark.circle.fill" : "circle")
                            }
                            .buttonStyle(.borderless)
                            .accessibilityLabel(item.isDone ? Names.markNotDone : Names.markDone)
                            Text(item.title)
                                .strikethrough(item.isDone)
                                .foregroundStyle(item.isDone ? .secondary : .primary)
                        }
                        .swipeActions {
                            Button(Names.delete, role: .destructive) {
                                perform { try await model.delete(item.id) }
                            }
                            Button(Names.rename) {
                                newName = item.title
                                renaming = item
                            }
                        }
                    }
                } footer: {
                    if model.isOffline { Text(Names.offline) }
                }
            }
            .navigationTitle(Names.title)
            .toolbar {
                if model.isSyncing { ProgressView() }
            }
            .refreshable { await model.sync() }
        }
        .task { await model.run() }
        .onChange(of: scenePhase) { _, phase in
            if phase == .active { Task { await model.sync() } }
        }
        .alert(Names.rename, isPresented: isRenaming) {
            TextField(Names.newTodo, text: $newName)
            Button(Names.save) {
                if let item = renaming {
                    perform { try await model.rename(item.id, to: newName) }
                }
            }
            Button(Names.cancel, role: .cancel) {}
        }
        .alert(Names.problem(failure), isPresented: hasFailure) {
            Button(Names.ok) { failure = nil }
        }
    }

    /// The field empties only when the to-do was saved; on a failure it keeps what was typed.
    private func add() {
        perform {
            try await model.add(title: newTitle)
            newTitle = ""
        }
    }

    /// Runs one of the model's actions and keeps its failure to show. In MV this screen state is the view's own.
    private func perform(_ action: @escaping @MainActor () async throws -> Void) {
        Task {
            do {
                try await action()
            } catch {
                failure = error as? TodoListModel.Failure ?? .failed
            }
        }
    }

    private var isRenaming: Binding<Bool> {
        Binding(get: { renaming != nil }, set: { if !$0 { renaming = nil } })
    }

    private var hasFailure: Binding<Bool> {
        Binding(get: { failure != nil }, set: { if !$0 { failure = nil } })
    }
}
