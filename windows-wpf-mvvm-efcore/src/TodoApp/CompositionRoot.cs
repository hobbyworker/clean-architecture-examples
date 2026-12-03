using System.IO;
using System.Net.Http;
using TodoApp.Data;
using TodoApp.Data.Local;
using TodoApp.Data.Remote;
using TodoApp.Domain.UseCases;
using TodoApp.Presentation;

namespace TodoApp;

/// <summary>
/// The composition root: the only file that knows Domain and Data, and the only place that knows which database and
/// which server are behind the window. It also hands the inner layers their clock and new ids.
/// </summary>
internal sealed class AppContainer
{
    /// <summary>The app's name, which also names its folder of data.</summary>
    private const string AppName = "TodoWPFEFCore";

    public AppContainer(ITodoLocalDataSource local, ITodoRemoteDataSource remote, TimeProvider clock)
    {
        var repository = new OfflineFirstTodoRepository(local, remote);
        TodoListViewModel = new TodoListViewModel(
            new ObserveTodos(repository),
            new AddTodo(repository, clock, Guid.NewGuid),
            new RenameTodo(repository, clock),
            new SetTodoDone(repository, clock),
            new DeleteTodo(repository, clock),
            new SyncTodos(repository),
            clock);
    }

    public TodoListViewModel TodoListViewModel { get; }

    /// <summary>
    /// The app as it runs: the database in %LOCALAPPDATA%\TodoWPFEFCore; the server from the environment variable
    /// TODO_SERVER_URL, else http://127.0.0.1:8000.
    /// </summary>
    public static AppContainer Live()
    {
        var address = Environment.GetEnvironmentVariable("TODO_SERVER_URL");
        var serverUrl = new Uri(string.IsNullOrEmpty(address) ? "http://127.0.0.1:8000" : address);
        var folder = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), AppName);
        Directory.CreateDirectory(folder);
        // A sample stops here when the database cannot be opened; a real app would explain and offer to start over.
        var local = EfCoreTodoLocalDataSource.Open(Path.Combine(folder, "Todo.db"));
        var http = new HttpClient { Timeout = TimeSpan.FromSeconds(10) };
        var remote = new HttpClientTodoRemoteDataSource(http, serverUrl);
        return new AppContainer(local, remote, TimeProvider.System);
    }
}
