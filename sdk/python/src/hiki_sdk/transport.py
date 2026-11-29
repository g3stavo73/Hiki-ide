"""Transports for the Hiki API."""

from __future__ import annotations

import urllib.request
from typing import Protocol


class Transport(Protocol):
    """Carries serialized request envelopes and returns serialized responses."""

    def send(self, request: str) -> str:
        """Sends one request envelope and returns one response envelope."""
        ...


class HttpTransport:
    """POSTs envelopes as JSON to a Hiki API endpoint."""

    def __init__(self, endpoint: str, timeout: float = 30.0) -> None:
        self._endpoint = endpoint
        self._timeout = timeout

    def send(self, request: str) -> str:
        http_request = urllib.request.Request(
            self._endpoint,
            data=request.encode("utf-8"),
            headers={"content-type": "application/json"},
            method="POST",
        )
        with urllib.request.urlopen(http_request, timeout=self._timeout) as response:
            return response.read().decode("utf-8")
