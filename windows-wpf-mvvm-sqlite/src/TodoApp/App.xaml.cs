using System.Windows;
using TodoApp.Views;

namespace TodoApp;

/// <summary>
/// The app as WPF runs it. At startup it asks the composition root for the screen state, once, and opens the window
/// with it; it knows nothing else of the app.
/// </summary>
public partial class App : Application
{
    protected override void OnStartup(StartupEventArgs e)
    {
        base.OnStartup(e);
        MainWindow = new TodoListWindow(AppContainer.Live().TodoListViewModel);
        MainWindow.Show();
    }
}
