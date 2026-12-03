class TodoError(Exception):
    """Every error the domain raises."""


class InvalidTitle(TodoError):
    """A title that is empty after trimming, or longer than 200 code points."""
