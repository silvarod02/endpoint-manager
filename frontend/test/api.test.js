import test from 'node:test'
import assert from 'node:assert/strict'
import { request } from '../src/api.js'

test('envia o JWT e o JSON ao cadastrar um ativo', async (context) => {
  const body = { tag: 'EQ-100' }
  const fetch = context.mock.method(globalThis, 'fetch', async () => Response.json({ id: 1 }, { status: 201 }))
  assert.deepEqual(await request('assets', { method: 'POST', token: 'jwt-de-teste', body }), { id: 1 })
  const [path, options] = fetch.mock.calls[0].arguments
  assert.equal(path, '/api/assets')
  assert.equal(options.headers.Authorization, 'Bearer jwt-de-teste')
  assert.equal(options.body, JSON.stringify(body))
})

test('trata uma sessão expirada e uma exclusão sem corpo', async (context) => {
  context.mock.method(globalThis, 'fetch', async (path) =>
    path.endsWith('assets') ? new Response(null, { status: 401 }) : new Response(null, { status: 204 }))
  await assert.rejects(request('assets'), { status: 401 })
  assert.equal(await request('assets/1', { method: 'DELETE' }), undefined)
})
