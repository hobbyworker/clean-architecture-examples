import SwiftUI
import Presentation

/// The to-do list. It draws the view model's values and passes the user's taps on; it decides nothing.
struct TodoListView: View {
    @Bindable var viewModel: TodoListViewModel
    @Environment(\.scenePhase) private var scenePhase
    @State private var renaming: TodoListViewModel.Row?
    @State private var newName = ""

    var body: some View {
        NavigationStack {
            List {
                Section {
                    HStack {
                        TextField(Names.newTodo, text: $viewModel.newTitle)
                            .submitLabel(.done)
                            .onSubmit { Task { await viewModel.add() } }
                        Button(Names.add) { Task { await viewModel.add() } }
                    }
                }
                Section {
                    ForEach(viewModel.rows) { row in
                        HStack {
                            Button {
                                Task { await viewModel.toggleDone(row) }
                            } label: {
                                Image(systemName: row.isDone ? "checkmark.circle.fill" : "circle")
                            }
                            .buttonStyle(.borderless)
                            .accessibilityLabel(row.isDone ? Names.markNotDone : Names.markDone)
                            Text(row.title)
                                .strikethrough(row.isDone)
                                .foregroundStyle(row.isDone ? .secondary : .primary)
                        }
                        .swipeActions {
                            Button(Names.delete, role: .destructive) { Task { await viewModel.delete(row.id) } }
                            Button(Names.rename) {
                                newName = row.title
                                renaming = row
                            }
                        }
                    }
                } footer: {
                    if viewModel.isOffline { Text(Names.offline) }
                }
            }
            .navigationTitle(Names.title)
            .toolbar {
                if viewModel.isSyncing { ProgressView() }
            }
            .refreshable { await viewModel.sync() }
        }
        .task { await viewModel.run() }
        .onChange(of: scenePhase) { _, phase in
            if phase == .active { Task { await viewModel.sync() } }
        }
        .alert(Names.rename, isPresented: isRenaming) {
            TextField(Names.newTodo, text: $newName)
            Button(Names.save) {
                if let row = renaming { Task { await viewModel.rename(row.id, to: newName) } }
            }
            Button(Names.cancel, role: .cancel) {}
        }
        .alert(Names.problem(viewModel.problem), isPresented: hasProblem) {
            Button(Names.ok) { viewModel.dismissProblem() }
        }
    }

    private var isRenaming: Binding<Bool> {
        Binding(get: { renaming != nil }, set: { if !$0 { renaming = nil } })
    }

    private var hasProblem: Binding<Bool> {
        Binding(get: { viewModel.problem != nil }, set: { if !$0 { viewModel.dismissProblem() } })
    }
}
