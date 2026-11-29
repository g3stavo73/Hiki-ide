"""Payload types of the Hiki API."""

from __future__ import annotations

from dataclasses import dataclass
from typing import Any


@dataclass(frozen=True, slots=True)
class Workspace:
    """Named collection of folders inside a project."""

    id: str
    name: str
    folders: tuple[str, ...] = ()

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> Workspace:
        return cls(
            id=str(data["id"]),
            name=str(data["name"]),
            folders=tuple(str(folder) for folder in data.get("folders", [])),
        )


@dataclass(frozen=True, slots=True)
class Project:
    """A Hiki project."""

    id: str
    name: str
    kind: str
    root: str
    workspaces: tuple[Workspace, ...] = ()

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> Project:
        return cls(
            id=str(data["id"]),
            name=str(data["name"]),
            kind=str(data["kind"]),
            root=str(data["root"]),
            workspaces=tuple(
                Workspace.from_dict(workspace) for workspace in data.get("workspaces", [])
            ),
        )


@dataclass(frozen=True, slots=True)
class Document:
    """An open document returned by the editor engine."""

    id: str
    text: str
    revision: int

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> Document:
        return cls(
            id=str(data["id"]),
            text=str(data["text"]),
            revision=int(data["revision"]),
        )
