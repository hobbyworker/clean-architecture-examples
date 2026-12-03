using System.ComponentModel;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Input;
using TodoApp.Presentation;
using Windows.Graphics;
using Windows.System;
using Windows.UI.Text;

namespace TodoApp.Views;

/// <summary>
/// The to-do list. It draws the view model's values and passes the user's clicks and keys on; it decides nothing.
/// Its words are in <see cref="Names"/>.
/// </summary>
public sealed partial class TodoListWindow : Window
{
    private readonly CancellationTokenSource open = new();

    public TodoListWindow(TodoListViewModel viewModel)
    {
        ViewModel = viewModel;
        InitializeComponent();
        Title = Names.Title;
        ViewModel.PropertyChanged += OnViewModelPropertyChanged;
        Activated += OnActivated;
        Closed += OnClosed;
    }

    public TodoListViewModel ViewModel { get; }

    // How a row looks, for the row template's bindings: a circle that fills when the to-do is done, and a done title
    // struck through and dimmed.

    public static string DoneGlyph(bool isDone) => isDone ? "\uEC61" : "\uEA3A";

    public static TextDecorations TitleDecorations(bool isDone) =>
        isDone ? TextDecorations.Strikethrough : TextDecorations.None;

    public static double TitleOpacity(bool isDone) => isDone ? 0.6 : 1;

    private async void OnLoaded(object sender, RoutedEventArgs e)
    {
        // The size of a list, at the display's scale.
        var scale = Root.XamlRoot.RasterizationScale;
        AppWindow.Resize(new SizeInt32((int)(480 * scale), (int)(640 * scale)));
        await ViewModel.RunAsync(open.Token);
    }

    // Once closed, the window lets go of the view model: nothing it does afterwards reaches a window that is gone.
    private void OnClosed(object sender, WindowEventArgs args)
    {
        open.Cancel();
        Bindings.StopTracking();
        ViewModel.PropertyChanged -= OnViewModelPropertyChanged;
    }

    // Coming to the front is when the list may be behind the other devices.
    private void OnActivated(object sender, WindowActivatedEventArgs args)
    {
        if (args.WindowActivationState != WindowActivationState.Deactivated)
        {
            ViewModel.SyncCommand.Execute(null);
        }
    }

    private void OnNewTitleKeyDown(object sender, KeyRoutedEventArgs e)
    {
        if (e.Key == VirtualKey.Enter)
        {
            e.Handled = true;
            ViewModel.AddCommand.Execute(null);
        }
    }

    // A row reads as its title to a screen reader; the list item would otherwise take the row's ToString.
    private void OnRowContainerChanging(ListViewBase sender, ContainerContentChangingEventArgs args)
    {
        if (args.Item is TodoRow row)
        {
            AutomationProperties.SetName(args.ItemContainer, row.Title);
        }
    }

    private void OnToggleDone(object sender, RoutedEventArgs e) => ViewModel.ToggleDoneCommand.Execute(RowOf(sender));

    private void OnDelete(object sender, RoutedEventArgs e) => ViewModel.DeleteCommand.Execute(RowOf(sender).Id);

    private async void OnRename(object sender, RoutedEventArgs e)
    {
        var row = RowOf(sender);
        var title = new TextBox { Text = row.Title, PlaceholderText = Names.NewTodo };
        AutomationProperties.SetName(title, Names.NewTodo);
        var dialog = new ContentDialog
        {
            XamlRoot = Root.XamlRoot,
            Title = Names.Rename,
            Content = title,
            PrimaryButtonText = Names.Save,
            CloseButtonText = Names.Cancel,
            DefaultButton = ContentDialogButton.Primary,
        };
        if (await dialog.ShowAsync() == ContentDialogResult.Primary)
        {
            await ViewModel.RenameAsync(row.Id, title.Text);
        }
    }

    private async void OnViewModelPropertyChanged(object? sender, PropertyChangedEventArgs e)
    {
        if (e.PropertyName != nameof(TodoListViewModel.Problem) || ViewModel.Problem is not { } problem)
        {
            return;
        }
        var dialog = new ContentDialog
        {
            XamlRoot = Root.XamlRoot,
            Content = Names.Problem(problem),
            CloseButtonText = Names.Ok,
        };
        await dialog.ShowAsync();
        ViewModel.DismissProblem();
    }

    private static TodoRow RowOf(object sender) => (TodoRow)((FrameworkElement)sender).DataContext;
}
