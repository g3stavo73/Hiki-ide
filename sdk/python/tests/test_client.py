"""Tests for the Python SDK."""

from __future__ import annotations

import json
import unittest

from hiki_sdk import HikiClient, HikiError, Project


def ok(result: object) -> str:
    return json.dumps({"api": "hiki", "version": 1, "id": "py-1", "status": "ok", "result": result})


def failure(code: str, message: str) -> str:
    return json.dumps(
        {
            "api": "hiki",
            "version": 1,
            "id": "py-1",
            "status": "error",
            "error": {"code": code, "message": message},
        }
    )


class FakeTransport:
    def __init__(self, response: str) -> None:
        self.response = response
        self.requests: list[dict[str, object]] = []

    def send(self, request: str) -> str:
        self.requests.append(json.loads(request))
        return self.response


class ClientTest(unittest.TestCase):
    def test_sends_versioned_envelope(self) -> None:
        transport = FakeTransport(
            ok(
                {
                    "project": {
                        "id": "demo",
                        "name": "Demo",
                        "kind": "application",
                        "root": "/work",
                        "workspaces": [],
                    }
                }
            )
        )
        client = HikiClient(transport)

        project = client.create_project("Demo", "/work")

        self.assertIsInstance(project, Project)
        self.assertEqual(project.id, "demo")
        self.assertEqual(len(transport.requests), 1)
        self.assertEqual(transport.requests[0]["api"], "hiki")
        self.assertEqual(transport.requests[0]["version"], 1)
        self.assertEqual(transport.requests[0]["op"]["op"], "project_create")

    def test_lists_projects(self) -> None:
        client = HikiClient(FakeTransport(ok({"projects": []})))

        self.assertEqual(client.list_projects(), [])

    def test_maps_api_errors(self) -> None:
        client = HikiClient(FakeTransport(failure("project_not_found", "missing")))

        with self.assertRaises(HikiError) as raised:
            client.list_projects()

        self.assertEqual(raised.exception.code, "project_not_found")
        self.assertEqual(raised.exception.message, "missing")

    def test_rejects_incompatible_envelope(self) -> None:
        response = json.dumps(
            {"api": "hiki", "version": 2, "id": "py-1", "status": "ok", "result": {}}
        )
        client = HikiClient(FakeTransport(response))

        with self.assertRaises(HikiError) as raised:
            client.capabilities()

        self.assertEqual(raised.exception.code, "protocol_error")

    def test_rejects_malformed_response(self) -> None:
        client = HikiClient(FakeTransport("{not json"))

        with self.assertRaises(HikiError):
            client.capabilities()

    def test_applies_edits(self) -> None:
        transport = FakeTransport(ok({"revision": 2}))
        client = HikiClient(transport)

        revision = client.apply_edits("demo:a.txt", 1, [])

        self.assertEqual(revision, 2)
        self.assertEqual(transport.requests[0]["op"]["document_id"], "demo:a.txt")


if __name__ == "__main__":
    unittest.main()
