class TodoError(Exception):
    """Every error the use cases report. The inner layers catch this type and nothing else."""


class InvalidTitle(TodoError):
    """The title is empty after trimming, or longer than 200 code points. Nothing is saved."""


class NotFound(TodoError):
    """There is no to-do with that id."""


class SyncFailed(TodoError):
    """The server could not be reached or refused the request. Local changes stay pending."""
