# TypeScript SDK

Client for the Hiki API used by extensions, tooling and automation.

```ts
import { HikiClient, HttpTransport } from '@hiki/sdk';

const client = new HikiClient(new HttpTransport('http://127.0.0.1:7331/hiki'));
const project = await client.createProject({ name: 'Demo', root: '/work/demo' });
const projects = await client.listProjects();
```

The SDK has no runtime dependencies. Implement `Transport` to send the same JSON envelopes over any
channel; `HttpTransport` uses `fetch`.

## Scripts

```bash
npm run build      # emit dist/
npm run typecheck  # type-check without emitting
npm test           # build, then run node:test
```
