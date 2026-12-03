using System.Windows;

namespace TodoApp.Views;

/// <summary>
/// The rename dialog: a new title, then Save or Cancel. What the title may be is the domain's to say.
/// </summary>
public partial class RenameWindow : Window
{
    public RenameWindow(string title)
    {
        InitializeComponent();
        NewTitle.Text = title;
        NewTitle.SelectAll();
    }

    public string EnteredTitle => NewTitle.Text;

    private void OnSave(object sender, RoutedEventArgs e) => DialogResult = true;
}
