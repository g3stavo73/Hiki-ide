import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import test from 'node:test';

import { activate } from '../dist/index.js';

const manifestUrl = new URL('../manifest.json', import.meta.url);

test('manifest follows the extension contract', async () => {
  const manifest = JSON.parse(await readFile(manifestUrl, 'utf8'));

  assert.equal(manifest.id, 'dev.hiki.hello-world');
  assert.match(manifest.id, /^[a-z0-9-]+(\.[a-z0-9-]+)+$/);
  assert.deepEqual(manifest.permissions, ['workspace.read']);
  assert.equal(manifest.entry.kind, 'typescript');
  assert.ok(manifest.api.min <= manifest.api.max);
});

test('activate registers its command', () => {
  const commands = new Map();
  activate({
    apiVersion: '1.0.0',
    registerCommand(id, run) {
      commands.set(id, run);
    },
  });

  assert.ok(commands.has('hello-world.greet'));
});
