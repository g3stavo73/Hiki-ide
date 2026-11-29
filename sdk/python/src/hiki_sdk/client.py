"""Client for the Hiki API."""

from __future__ import annotations

import json
from typing import Any

from hiki_sdk.transport import Transport
from hiki_sdk.types import Document, Project

API_NAME = "hiki"
API_VERSION = 1


class HikiError(Exception):
    """Error raised when the platform rejects an operation or the envelope is invalid."""

    def __init__(self, code: str, message: str) -> None:
        super().__init__(f"{code}: {message}")
        self.code = code
        self.message = message


class HikiClient:
    """Sends versioned operations to a Hiki API transport."""

    def __init__(self, transport: Transport) -> None:
        self._transport = transport
        self._next_id = 1

    def request(self, operation: dict[str, Any]) -> Any:
        """Sends one operation and returns its result payload."""
        envelope = {
            "api": API_NAME,
            "version": API_VERSION,
            "id": f"py-{self._next_id}",
            "op": operation,
        }
        self._next_id += 1

        raw = self._transport.send(json.dumps(envelope))
        try:
            response = json.loads(raw)
        except json.JSONDecodeError as error:
            raise HikiError("protocol_error", f"malformed response: {error}") from error

        if response.get("api") != API_NAME or response.get("version") != API_VERSION:
            api = response.get("api")
            version = response.get("version")
            raise HikiError("protocol_error", f"unexpected envelope: api {api}, version {version}")

        if response.get("status") == "error":
            error = response.get("error", {})
            raise HikiError(str(error.get("code", "internal_error")), str(error.get("message", "")))

        return response.get("result")

    def capabilities(self) -> dict[str, Any]:
        """Reports API capabilities and registered engines."""
        return self.request({"op": "system_capabilities"})

    def create_project(
        self,
        name: str,
        root: str,
        kind: str = "application",
    ) -> Project:
        """Creates a project and returns it."""
        result = self.request({"op": "project_create", "name": name, "kind": kind, "root": root})
        return Project.from_dict(result["project"])

    def list_projects(self) -> list[Project]:
        """Lists projects."""
        result = self.request({"op": "project_list"})
        return [Project.from_dict(project) for project in result["projects"]]

    def open_document(self, project_id: str, path: str) -> Document:
        """Opens a document and returns its text and revision."""
        result = self.request({"op": "document_open", "project_id": project_id, "path": path})
        return Document.from_dict(result["document"])

    def apply_edits(
        self,
        document_id: str,
        revision: int,
        edits: list[dict[str, Any]],
    ) -> int:
        """Applies edits to a document and returns the new revision."""
        result = self.request(
            {
                "op": "document_apply_edits",
                "document_id": document_id,
                "revision": revision,
                "edits": edits,
            }
        )
        return int(result["revision"])

    def install_extension(self, manifest: dict[str, Any]) -> dict[str, Any]:
        """Installs an extension from its manifest."""
        return self.request({"op": "extension_install", "manifest": manifest})
