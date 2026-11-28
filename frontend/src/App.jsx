import { useCallback, useEffect, useState } from 'react'
import { Activity, Boxes, CircleCheck, ClipboardList, LogOut, Menu, Monitor, UsersRound, Wrench, X } from 'lucide-react'
import { request } from './api.js'
import { labels, sections } from './catalog.js'
import Records from './Records.jsx'

const sessionKey = 'endpoint-manager-session'
const summaries = [
  ['assets', 'Ativos cadastrados', Boxes],
  ['available', 'Ativos disponíveis', CircleCheck],
  ['employees', 'Colaboradores', UsersRound],
  ['activeTickets', 'Chamados ativos', ClipboardList],
  ['maintenances', 'Manutenções registradas', Wrench],
]

function readSession() {
  try { return JSON.parse(sessionStorage.getItem(sessionKey)) } catch { return null }
}

function Brand() {
  return <div className="brand"><span className="brand-icon"><Monitor size={21} /></span>
    <div>Endpoint<span>Manager</span><small>Gestão de TI</small></div>
  </div>
}

function Login({ onLogin }) {
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  async function submit(event) {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      const body = Object.fromEntries(new FormData(event.currentTarget))
      onLogin(await request('auth/login', { method: 'POST', body }))
    } catch (failure) {
      setError(failure.message)
    } finally {
      setBusy(false)
    }
  }
  return <main className="login">
    <div className="login-art"><Brand /><Activity size={240} strokeWidth={0.55} aria-hidden="true" /></div>
    <section className="login-panel">
      <form onSubmit={submit} className="login-form">
        <div className="mobile-brand"><Brand /></div>
        <h1>Acesse sua conta</h1>
        <p>Gerencie ativos e serviços de TI.</p>
        <label>E-mail<input name="email" type="email" required maxLength={160} autoComplete="username" /></label>
        <label>Senha<input name="password" type="password" required maxLength={72} autoComplete="current-password" /></label>
        {error && <p role="alert" className="error">{error}</p>}
        <button className="primary" disabled={busy}>{busy ? 'Entrando…' : 'Entrar'}</button>
      </form>
    </section>
  </main>
}

function Dashboard({ call }) {
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [revision, setRevision] = useState(0)
  useEffect(() => {
    const controller = new AbortController()
    call('dashboard', { signal: controller.signal }).then(setData).catch((failure) => {
      if (failure.name !== 'AbortError') setError(failure.message)
    })
    return () => controller.abort()
  }, [call, revision])
  if (error) return <div role="alert" className="error">{error} <button onClick={() => { setError(''); setRevision(revision + 1) }}>Tentar novamente</button></div>
  if (!data) return <p role="status">Carregando indicadores…</p>
  return <div className="cards">
    {summaries.filter(([key]) => data[key] != null).map(([key, label, Icon]) =>
      <article key={key} className="metric"><div className="metric-icon"><Icon size={21} /></div>
        <p>{label}</p><strong>{data[key].toLocaleString('pt-BR')}</strong></article>
    )}
  </div>
}

export default function App() {
  const [session, setSession] = useState(readSession)
  const [page, setPage] = useState('dashboard')
  const [menuOpen, setMenuOpen] = useState(false)
  const logout = useCallback(() => {
    sessionStorage.removeItem(sessionKey)
    setSession(null)
    setPage('dashboard')
    setMenuOpen(false)
  }, [])
  const call = useCallback(async (path, options) => {
    try { return await request(path, { ...options, token: session?.token }) }
    catch (failure) {
      if (failure.status === 401) logout()
      throw failure
    }
  }, [session?.token, logout])
  if (!session) return <Login onLogin={(next) => {
    sessionStorage.setItem(sessionKey, JSON.stringify(next))
    setSession(next)
  }} />
  return <div className="shell">
    {menuOpen && <button className="backdrop" aria-label="Fechar menu" onClick={() => setMenuOpen(false)} />}
    <aside id="sidebar" className={`sidebar ${menuOpen ? 'open' : ''}`}>
      <Brand />
      <nav aria-label="Navegação principal">
        {Object.entries(sections).filter(([, item]) => !item.staff || session.role !== 'SOLICITANTE').map(([key, item]) =>
          <button key={key} type="button" aria-current={key === page ? 'page' : undefined} onClick={() => { setPage(key); setMenuOpen(false) }}>
            <item.icon size={19} />{item.label}
          </button>
        )}
      </nav>
      <div className="sidebar-footer"><button type="button" onClick={logout}><LogOut size={18} /> Sair</button></div>
    </aside>
    <div className="workspace">
      <header className="topbar">
        <button type="button" className="menu-button icon-button" aria-label={menuOpen ? 'Fechar menu' : 'Abrir menu'}
          aria-expanded={menuOpen} aria-controls="sidebar" onClick={() => setMenuOpen(!menuOpen)}>{menuOpen ? <X /> : <Menu />}</button>
        <div className="profile"><span className="avatar" aria-hidden="true">{session.name.slice(0, 1).toUpperCase()}</span>
          <div><strong>{session.name}</strong><small>{labels[session.role]}</small></div></div>
      </header>
      <main className="content">
        <h1>{sections[page].label}</h1>
        {page === 'dashboard' ? <Dashboard call={call} /> : <Records key={page} page={page} role={session.role} call={call} />}
      </main>
    </div>
  </div>
}
