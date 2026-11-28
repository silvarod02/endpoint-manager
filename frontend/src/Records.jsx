import { useEffect, useRef, useState } from 'react'
import { Eye, Pencil, Plus, Search, Trash2, X } from 'lucide-react'
import { formatCell, labels, sections } from './catalog.js'

const fields = {
  assets: [
    ['tag', 'Patrimônio', 40], ['name', 'Nome do equipamento', 120], ['category', 'Categoria', 80],
    ['status', 'Status', 'select', ['DISPONIVEL', 'EM_USO', 'MANUTENCAO', 'BAIXADO']],
    ['employeeId', 'Colaborador', 'reference', 'employees', 'name'],
  ],
  employees: [['name', 'Nome', 120], ['email', 'E-mail', 160, 'email'], ['department', 'Departamento', 100]],
  tickets: [['title', 'Assunto', 150], ['description', 'Descrição', 2000, 'textarea'],
    ['priority', 'Prioridade', 'select', ['BAIXA', 'MEDIA', 'ALTA']], ['assetId', 'Ativo', 'reference', 'assets', 'name']],
  maintenances: [['assetId', 'Ativo', 'reference', 'assets', 'name'], ['performedOn', 'Data da manutenção', null, 'date'],
    ['description', 'Descrição', 2000, 'textarea']],
}

function Field({ field, value, references, required }) {
  const [name, label, limit, type, display] = field
  return <label><span id={'field-' + name}>{label}</span>
    {limit === 'select' ? <select aria-labelledby={'field-' + name} name={name} defaultValue={value ?? type[0]} required>{type.map((key) => <option key={key} value={key}>{labels[key]}</option>)}</select>
      : limit === 'reference' ? <select aria-labelledby={'field-' + name} name={name} defaultValue={value ?? ''} required={required}>
        <option value="">{required ? 'Selecione' : 'Sem vínculo'}</option>
        {(references[type] ?? []).map((row) => <option value={row.id} key={row.id}>{row.tag ? `${row.tag} · ` : ''}{row[display]}</option>)}
      </select>
      : type === 'textarea' ? <textarea name={name} defaultValue={value} required maxLength={limit} rows={4} />
      : <input name={name} defaultValue={value} required type={type ?? 'text'} maxLength={limit ?? undefined} />}
  </label>
}

function Editor({ page, role, modal, references, close, save, busy, error }) {
  const dialog = useRef(null)
  const [status, setStatus] = useState('EM_ATENDIMENTO')
  useEffect(() => { dialog.current?.showModal() }, [])
  const { mode, row } = modal
  const detail = mode === 'detail'
  const deleting = mode === 'delete'
  const ticketEdit = page === 'tickets' && mode === 'edit'
  const title = detail ? row.title : deleting ? 'Confirmar exclusão' : `${mode === 'edit' ? 'Editar' : 'Cadastrar'} ${sections[page].singular}`
  return <dialog ref={dialog} aria-labelledby="editor-title" onCancel={(event) => { event.preventDefault(); if (!busy) close() }}>
    <div className="modal-heading"><h2 id="editor-title">{title}</h2>
      <button type="button" className="icon-button" aria-label="Fechar" disabled={busy} onClick={close}><X size={20} /></button>
    </div>
    {detail ? <dl className="details">
      {[[ 'description', 'Descrição' ], ['status', 'Status'], ['asset', 'Ativo'], ['resolution', 'Resolução'], ['closedAt', 'Encerramento']].map(([key, label]) =>
        <div key={key}><dt>{label}</dt><dd>{formatCell(key, row[key])}</dd></div>
      )}
    </dl> : <form onSubmit={(event) => { event.preventDefault(); save(Object.fromEntries(new FormData(event.currentTarget))) }}>
      {deleting ? <p>Excluir <strong>{row.name}</strong>?</p>
        : ticketEdit ? <>
          <label><span id="ticket-status-label">Status</span><select aria-labelledby="ticket-status-label" name="status" value={status} onChange={(event) => setStatus(event.target.value)}>
            <option value="EM_ATENDIMENTO">Em atendimento</option><option value="ENCERRADO">Encerrado</option>
          </select></label>
          {status === 'ENCERRADO' && <Field field={['resolution', 'Resolução', 2000, 'textarea']} />}
        </>
          : fields[page].filter(([name]) => role !== 'SOLICITANTE' || name !== 'assetId').map((field) =>
            <Field key={field[0]} field={field} value={row?.[field[0]]} references={references} required={page === 'maintenances'} />
          )}
      {error && <p role="alert" className="error">{error}</p>}
      <div className="modal-actions"><button type="button" className="secondary" disabled={busy} onClick={close}>Cancelar</button>
        <button className={deleting ? 'danger' : 'primary'} disabled={busy}>{busy ? 'Salvando…' : deleting ? 'Excluir' : 'Salvar'}</button>
      </div>
    </form>}
  </dialog>
}

export default function Records({ page, role, call }) {
  const section = sections[page]
  const staff = role !== 'SOLICITANTE'
  const admin = role === 'ADMIN'
  const [rows, setRows] = useState([])
  const [references, setReferences] = useState({})
  const [query, setQuery] = useState('')
  const [filter, setFilter] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [modal, setModal] = useState(null)
  const [modalError, setModalError] = useState('')
  const [busy, setBusy] = useState(false)
  const [revision, setRevision] = useState(0)

  useEffect(() => {
    const controller = new AbortController()
    const options = { signal: controller.signal }
    const related = page === 'assets' ? 'employees' : staff && ['tickets', 'maintenances'].includes(page) ? 'assets' : null
    Promise.all([call(page, options), related ? call(related, options) : null])
      .then(([data, values]) => {
        if (controller.signal.aborted) return
        setRows(data)
        setReferences(related ? { [related]: values } : {})
      })
      .catch((failure) => { if (!controller.signal.aborted) setError(failure.message) })
      .finally(() => { if (!controller.signal.aborted) setLoading(false) })
    return () => controller.abort()
  }, [call, page, staff, revision])

  function open(mode, row) { setModalError(''); setModal({ mode, row }) }
  function reload() { setLoading(true); setError(''); setRevision((value) => value + 1) }

  async function save(form) {
    setBusy(true)
    setModalError('')
    const { mode, row } = modal
    const method = mode === 'delete' ? 'DELETE' : mode === 'create' ? 'POST' : page === 'tickets' ? 'PATCH' : 'PUT'
    for (const key of ['assetId', 'employeeId']) {
      if (key in form) form[key] = form[key] ? Number(form[key]) : null
    }
    try {
      await call(row ? `${page}/${row.id}` : page, { method, body: method === 'DELETE' ? undefined : form })
      setModal(null)
      reload()
    } catch (failure) {
      setModalError(failure.message)
    } finally {
      setBusy(false)
    }
  }

  const filterKey = { employees: 'department', maintenances: 'asset' }[page] ?? 'status'
  const filterOptions = section.filters ?? [...new Set(rows.map((row) => row[filterKey]))]
    .sort((first, second) => first.localeCompare(second, 'pt-BR'))
  const filterLabel = { department: 'departamento', asset: 'equipamento', status: 'status' }[filterKey]
  const term = query.trim().toLocaleLowerCase('pt-BR')
  const records = rows.filter((row) => {
    return (!filter || row[filterKey] === filter) && section.columns.some(([key]) =>
      String(formatCell(key, row[key])).toLocaleLowerCase('pt-BR').includes(term))
  })
  const showActions = page === 'assets' || page === 'tickets' || (page === 'employees' && admin)
  return <section className="record-panel" aria-label={section.label}>
    <div className="toolbar">
      <label className="search"><Search size={18} /><input type="search" aria-label="Pesquisar registros" placeholder="Pesquisar registros" value={query}
        onChange={(event) => setQuery(event.target.value)} /></label>
      {filterOptions.length > 0 && <select className="status-filter" aria-label={`Filtrar por ${filterLabel}`} value={filter} onChange={(event) => setFilter(event.target.value)}>
        <option value="">Todos</option>{filterOptions.map((value) => <option key={value} value={value}>{formatCell(filterKey, value)}</option>)}
      </select>}
      {(page !== 'employees' || admin) && <button type="button" className="primary create" disabled={loading || !!error} onClick={() => open('create')}>
        <Plus size={18} /> Cadastrar {section.singular}</button>}
    </div>
    {error ? <p className="error panel-message" role="alert">{error} <button onClick={reload}>Tentar novamente</button></p>
      : loading ? <p className="panel-message" role="status">Carregando registros…</p>
      : <div className="table-scroll" tabIndex={0} aria-label={section.label}>
        <table><thead><tr>{section.columns.map(([key, label]) => <th key={key} scope="col">{label}</th>)}
          {showActions && <th scope="col">Ações</th>}</tr></thead>
          <tbody>{records.map((row) => <tr key={row.id}>
            {section.columns.map(([key]) => <td key={key}>{['status', 'priority'].includes(key)
              ? <span className="pill" data-value={row[key]}>{formatCell(key, row[key])}</span> : formatCell(key, row[key])}</td>)}
            {showActions && <td><div className="row-actions">
              {page === 'tickets' && <button className="icon-button" aria-label={`Ver chamado ${row.id}`} onClick={() => open('detail', row)}><Eye size={17} /></button>}
              {(page === 'assets' || (page === 'employees' && admin) || (page === 'tickets' && staff && row.status !== 'ENCERRADO')) &&
                <button className="icon-button" aria-label={`Editar ${row.name ?? row.title}`} onClick={() => open('edit', row)}><Pencil size={17} /></button>}
              {admin && (page === 'assets' || page === 'employees') &&
                <button className="icon-button delete" aria-label={`Excluir ${row.name}`} onClick={() => open('delete', row)}><Trash2 size={17} /></button>}
            </div></td>}
          </tr>)}
          {records.length === 0 && <tr><td colSpan={section.columns.length + Number(showActions)} className="panel-message">Nenhum registro encontrado.</td></tr>}</tbody>
        </table>
      </div>}
    {modal && <Editor page={page} role={role} modal={modal} references={references} close={() => setModal(null)} save={save} busy={busy} error={modalError} />}
  </section>
}
