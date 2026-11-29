import assert from 'node:assert/strict';
import test from 'node:test';

import { HikiClient, HikiError } from '../dist/index.js';

function ok(result) {
  return JSON.stringify({
    api: 'hiki',
    version: 1,
    id: 'ts-1',
    status: 'ok',
    result,
  });
}

function failure(code, message) {
  return JSON.stringify({
    api: 'hiki',
    version: 1,
    id: 'ts-1',
    status: 'error',
    error: { code, message },
  });
}

class FakeTransport {
  requests = [];

  constructor(response) {
    this.response = response;
  }

  async send(request) {
    this.requests.push(JSON.parse(request));
    return this.response;
  }
}

test('sends a versioned envelope', async () => {
  const transport = new FakeTransport(
    ok({
      project: {
        id: 'demo',
        name: 'Demo',
        kind: 'application',
        root: '/work',
        workspaces: [],
      },
    }),
  );
  const client = new HikiClient(transport);

  const project = await client.createProject({ name: 'Demo', root: '/work' });

  assert.equal(project.id, 'demo');
  assert.equal(transport.requests.length, 1);
  assert.equal(transport.requests[0].api, 'hiki');
  assert.equal(transport.requests[0].version, 1);
  assert.equal(transport.requests[0].op.op, 'project_create');
});

test('lists projects', async () => {
  const client = new HikiClient(new FakeTransport(ok({ projects: [] })));

  assert.deepEqual(await client.listProjects(), []);
});

test('maps api errors', async () => {
  const client = new HikiClient(new FakeTransport(failure('project_not_found', 'missing')));

  await assert.rejects(client.listProjects(), (error) => {
    assert.ok(error instanceof HikiError);
    assert.equal(error.code, 'project_not_found');
    assert.equal(error.message, 'missing');
    return true;
  });
});

test('rejects incompatible envelopes', async () => {
  const response = JSON.stringify({
    api: 'hiki',
    version: 2,
    id: 'ts-1',
    status: 'ok',
    result: {},
  });
  const client = new HikiClient(new FakeTransport(response));

  await assert.rejects(client.capabilities(), (error) => {
    assert.ok(error instanceof HikiError);
    assert.equal(error.code, 'protocol_error');
    return true;
  });
});

test('rejects malformed responses', async () => {
  const client = new HikiClient(new FakeTransport('{not json'));

  await assert.rejects(client.capabilities(), HikiError);
});
