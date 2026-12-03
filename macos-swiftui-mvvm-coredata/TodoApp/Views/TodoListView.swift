import AppKit
import SwiftUI
import Presentation

/// The to-do list. It draws the view model's values and passes the user's clicks on; it decides nothing.
struct TodoListView: View {
    @Bindable var viewModel: TodoListViewModel
    @State private var renaming: TodoListViewModel.Row?
    @State private var newName = ""

    var body: some View {
        List {
            Section {
                HStack {
                    TextField(Names.newTodo, text: $viewModel.newTitle)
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
                    .contextMenu {
                        Button(Names.rename) {
                            newName = row.title
                            renaming = row
                        }
                        Button(Names.delete, role: .destructive) { Task { await viewModel.delete(row.id) } }
                    }
                }
            } footer: {
                if viewModel.isOffline { Text(Names.offline) }
            }
        }
        .navigationTitle(Names.title)
        .toolbar {
            if viewModel.isSyncing { ProgressView().controlSize(.small) }
            Button(Names.sync, systemImage: "arrow.clockwise") { Task { await viewModel.sync() } }
                .keyboardShortcut("r")
                .disabled(viewModel.isSyncing)
        }
        .frame(minWidth: 360, minHeight: 320)
        .task { await viewModel.run() }
        .onReceive(NotificationCenter.default.publisher(for: NSApplication.didBecomeActiveNotification)) { _ in
            Task { await viewModel.sync() }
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
