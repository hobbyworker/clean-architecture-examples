using System.Diagnostics;
using TodoApp.Presentation;

namespace TodoApp.Views;

/// <summary>The words the window shows. They live with the window: the view model only says what happened.</summary>
public static class Names
{
    public static string Title => "To-dos";

    public static string NewTodo => "New to-do";

    public static string Add => "Add";

    public static string Sync => "Sync";

    public static string Rename => "Rename";

    public static string Delete => "Delete";

    public static string Save => "Save";

    public static string Cancel => "Cancel";

    public static string Ok => "OK";

    public static string MarkDone => "Mark as done";

    public static string MarkNotDone => "Mark as not done";

    public static string Offline =>
        "Not synced: the server cannot be reached. Changes stay on this device until it can.";

    /// <summary>The name of a row's done button: what pressing it does.</summary>
    public static string DoneButton(bool isDone) => isDone ? MarkNotDone : MarkDone;

    public static string Problem(TodoProblem problem) => problem switch
    {
        TodoProblem.InvalidTitle => "Write a title of 1 to 200 characters.",
        TodoProblem.NotFound => "This to-do no longer exists.",
        TodoProblem.Failed => "Something went wrong. Try again.",
        _ => throw new UnreachableException(),
    };
}
