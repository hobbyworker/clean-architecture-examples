"""The web layer: the HTTP routes of spec/openapi.yaml and the API models."""

from .api import build_app

__all__ = ["build_app"]
