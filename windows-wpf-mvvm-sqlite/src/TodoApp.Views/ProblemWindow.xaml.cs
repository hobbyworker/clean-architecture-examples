using System.Windows;

namespace TodoApp.Views;

/// <summary>A problem with something the user did, in the window's words, and OK.</summary>
public partial class ProblemWindow : Window
{
    public ProblemWindow(string message)
    {
        InitializeComponent();
        Message.Text = message;
    }
}
