import assert from 'node:assert/strict';
import test from 'node:test';

import { HttpTransport } from '../dist/index.js';

test('posts the envelope as JSON to the endpoint', async () => {
  const calls = [];
  const fakeFetch = async (input, init) => {
    calls.push({ input, init });
    return new Response('{"api":"hiki"}', { status: 200 });
  };

  const transport = new HttpTransport('http://example.test/api', fakeFetch);
  const response = await transport.send('{"api":"hiki"}');

  assert.equal(response, '{"api":"hiki"}');
  assert.equal(calls.length, 1);
  assert.equal(calls[0].input, 'http://example.test/api');
  assert.equal(calls[0].init.method, 'POST');
  assert.equal(calls[0].init.headers['content-type'], 'application/json');
  assert.equal(calls[0].init.body, '{"api":"hiki"}');
});

test('rejects non-success responses', async () => {
  const transport = new HttpTransport(
    'http://example.test/api',
    async () => new Response('', { status: 500 }),
  );
  await assert.rejects(() => transport.send('{}'), /status 500/);
});
