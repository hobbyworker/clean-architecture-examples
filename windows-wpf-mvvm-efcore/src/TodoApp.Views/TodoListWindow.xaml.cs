using System.ComponentModel;
using System.Windows;
using TodoApp.Presentation;

namespace TodoApp.Views;

/// <summary>
/// The to-do list. It draws the view model's values and passes the user's clicks and keys on; it decides nothing.
/// Its words are in <see cref="Names"/>.
/// </summary>
public partial class TodoListWindow : Window
{
    private readonly CancellationTokenSource open = new();

    public TodoListWindow(TodoListViewModel viewModel)
    {
        ViewModel = viewModel;
        InitializeComponent();
        DataContext = viewModel;
        ViewModel.PropertyChanged += OnViewModelPropertyChanged;
    }

    public TodoListViewModel ViewModel { get; }

    private async void OnLoaded(object sender, RoutedEventArgs e) => await ViewModel.RunAsync(open.Token);

    // Once closed, the window lets go of the view model: nothing it does afterwards reaches a window that is gone.
    private void OnClosed(object? sender, EventArgs e)
    {
        open.Cancel();
        ViewModel.PropertyChanged -= OnViewModelPropertyChanged;
        DataContext = null;
    }

    // Coming to the front is when the list may be behind the other devices.
    private void OnActivated(object? sender, EventArgs e) => ViewModel.SyncCommand.Execute(null);

    private async void OnRename(object sender, RoutedEventArgs e)
    {
        var row = (TodoRow)((FrameworkElement)sender).DataContext;
        var dialog = new RenameWindow(row.Title) { Owner = this };
        if (dialog.ShowDialog() == true)
        {
            await ViewModel.RenameAsync(row.Id, dialog.EnteredTitle);
        }
    }

    private void OnViewModelPropertyChanged(object? sender, PropertyChangedEventArgs e)
    {
        if (e.PropertyName != nameof(TodoListViewModel.Problem) || ViewModel.Problem is not { } problem)
        {
            return;
        }
        // After the change that set it has finished: a modal dialog runs a loop of its own, which should not run
        // inside the view model's code.
        Dispatcher.InvokeAsync(() =>
        {
            new ProblemWindow(Names.Problem(problem)) { Owner = this }.ShowDialog();
            ViewModel.DismissProblem();
        });
    }
}
