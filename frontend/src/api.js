export async function request(path, { token, method = 'GET', body, signal } = {}) {
  const headers = { Accept: 'application/json' }
  if (token) headers.Authorization = `Bearer ${token}`
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  const response = await fetch(`/api/${path}`, {
    method, headers, body: JSON.stringify(body), signal,
  })
  if (response.status === 204) return
  const data = response.headers.get('content-type')?.includes('application/json')
    ? await response.json()
    : null
  if (!response.ok || data === null) {
    const error = new Error(data?.message ?? ({
      401: 'Sua sessão expirou ou as credenciais são inválidas.',
      403: 'Seu perfil não tem permissão para esta ação.',
    }[response.status] ?? 'Não foi possível concluir a solicitação.'))
    error.status = response.status
    throw error
  }
  return data
}
