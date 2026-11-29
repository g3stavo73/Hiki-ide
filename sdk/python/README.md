# Python SDK

Standard-library-only client for the Hiki API, used by automation and test infrastructure.

```python
from hiki_sdk import HikiClient, HttpTransport

client = HikiClient(HttpTransport("http://127.0.0.1:7331/hiki"))
project = client.create_project(name="Demo", root="/work/demo")
for existing in client.list_projects():
    print(existing.id, existing.name)
```

Implement `Transport` to carry the same JSON envelopes over another channel. Errors raise
`HikiError` with the stable API `code`.
