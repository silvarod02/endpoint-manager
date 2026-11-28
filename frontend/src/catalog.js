import { Boxes, Gauge, UsersRound, Tickets, Wrench } from 'lucide-react'

export const labels = {
  ADMIN: 'Administrador', TECNICO: 'Técnico', SOLICITANTE: 'Solicitante',
  DISPONIVEL: 'Disponível', EM_USO: 'Em uso', MANUTENCAO: 'Em manutenção', BAIXADO: 'Baixado',
  ABERTO: 'Aberto', EM_ATENDIMENTO: 'Em atendimento', ENCERRADO: 'Encerrado',
  BAIXA: 'Baixa', MEDIA: 'Média', ALTA: 'Alta',
}

export const sections = {
  dashboard: { label: 'Visão geral', icon: Gauge },
  assets: { label: 'Ativos de TI', icon: Boxes, singular: 'ativo', staff: true,
    columns: [['tag', 'Patrimônio'], ['name', 'Equipamento'], ['category', 'Categoria'], ['status', 'Status'], ['employeeName', 'Colaborador']],
    filters: ['DISPONIVEL', 'EM_USO', 'MANUTENCAO', 'BAIXADO'] },
  employees: { label: 'Colaboradores', icon: UsersRound, singular: 'colaborador', staff: true,
    columns: [['name', 'Nome'], ['email', 'E-mail'], ['department', 'Departamento']] },
  tickets: { label: 'Chamados', icon: Tickets, singular: 'chamado',
    columns: [['id', 'Nº'], ['title', 'Assunto'], ['priority', 'Prioridade'], ['status', 'Status'], ['requester', 'Solicitante'], ['createdAt', 'Abertura']],
    filters: ['ABERTO', 'EM_ATENDIMENTO', 'ENCERRADO'] },
  maintenances: { label: 'Manutenções', icon: Wrench, singular: 'registro de manutenção', staff: true,
    columns: [['asset', 'Equipamento'], ['technician', 'Técnico'], ['performedOn', 'Data'], ['description', 'Descrição']] },
}

const codedFields = ['status', 'priority']

export function formatCell(key, value) {
  if (value == null || value === '') return '—'
  if (key === 'performedOn') return value.split('-').reverse().join('/')
  if (key === 'createdAt' || key === 'closedAt') {
    return new Date(value).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' })
  }
  return codedFields.includes(key) ? labels[value] ?? value : value
}
