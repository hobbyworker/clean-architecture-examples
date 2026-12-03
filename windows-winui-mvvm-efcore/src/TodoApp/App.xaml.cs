using Microsoft.UI.Xaml;
using TodoApp.Views;

namespace TodoApp;

/// <summary>
/// The app as WinUI runs it. At launch it asks the composition root for the screen state, once, and opens the window
/// with it; it knows nothing else of the app.
/// </summary>
public partial class App : Application
{
    private TodoListWindow? window;

    public App() => InitializeComponent();

    protected override void OnLaunched(LaunchActivatedEventArgs args)
    {
        window = new TodoListWindow(AppContainer.Live().TodoListViewModel);
        window.Activate();
    }
}
