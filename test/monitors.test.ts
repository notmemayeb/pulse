import { after, before, beforeEach, test } from 'node:test';
import assert from 'node:assert/strict';
import { sql } from 'drizzle-orm';
import { drizzle } from 'drizzle-orm/node-postgres';
import { buildApp } from '../src/app.ts';
import { config } from '../src/config.ts';

const app = buildApp();
const db = drizzle(config.DATABASE_URL);

before(() => app.ready());
beforeEach(() => db.execute(sql`truncate monitors`));
after(async () => {
  await app.close();
  await db.$client.end();
});

function create(body: object) {
  return app.inject({ method: 'POST', url: '/monitors', body });
}

test('POST /monitors creates a monitor with database defaults', async () => {
  const res = await create({ name: 'Example', url: 'https://example.com' });

  assert.equal(res.statusCode, 201);
  const { id, createdAt, ...rest } = res.json();
  assert.match(id, /^[0-9a-f-]{36}$/);
  assert.ok(Date.parse(createdAt));
  assert.deepEqual(rest, {
    name: 'Example',
    url: 'https://example.com',
    method: 'GET',
    expectedStatus: 200,
    intervalSec: 60,
    timeoutMs: 5000,
  });
});

test('POST /monitors rejects invalid input and stores nothing', async () => {
  const res = await create({ name: '', url: 'ftp://example.com', intervalSec: 1 });

  assert.equal(res.statusCode, 400);
  assert.match(res.json().message, /body\/name.*body\/url.*body\/intervalSec/);
  const list = await app.inject({ method: 'GET', url: '/monitors' });
  assert.deepEqual(list.json(), []);
});

test('GET /monitors lists monitors in creation order', async () => {
  await create({ name: 'First', url: 'https://a.example' });
  await create({ name: 'Second', url: 'https://b.example' });

  const res = await app.inject({ method: 'GET', url: '/monitors' });

  assert.equal(res.statusCode, 200);
  assert.deepEqual(
    res.json().map((m: { name: string }) => m.name),
    ['First', 'Second'],
  );
});

test('GET /monitors/:id returns 400 for a malformed id and 404 for an unknown one', async () => {
  const malformed = await app.inject({ method: 'GET', url: '/monitors/123' });
  const unknown = await app.inject({ method: 'GET', url: `/monitors/${crypto.randomUUID()}` });

  assert.equal(malformed.statusCode, 400);
  assert.equal(unknown.statusCode, 404);
  assert.equal(unknown.json().message, 'Monitor not found');
});

test('PATCH /monitors/:id changes only the given fields', async () => {
  const { id } = (await create({ name: 'Example', url: 'https://example.com', intervalSec: 30 })).json();

  const res = await app.inject({ method: 'PATCH', url: `/monitors/${id}`, body: { timeoutMs: 2000 } });

  assert.equal(res.statusCode, 200);
  assert.equal(res.json().timeoutMs, 2000);
  assert.equal(res.json().intervalSec, 30);
});

test('PATCH /monitors/:id rejects an empty body', async () => {
  const { id } = (await create({ name: 'Example', url: 'https://example.com' })).json();

  const res = await app.inject({ method: 'PATCH', url: `/monitors/${id}`, body: {} });

  assert.equal(res.statusCode, 400);
});

test('DELETE /monitors/:id deletes once, then returns 404', async () => {
  const { id } = (await create({ name: 'Example', url: 'https://example.com' })).json();

  const first = await app.inject({ method: 'DELETE', url: `/monitors/${id}` });
  const second = await app.inject({ method: 'DELETE', url: `/monitors/${id}` });

  assert.equal(first.statusCode, 204);
  assert.equal(second.statusCode, 404);
});
