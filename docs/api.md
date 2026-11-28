# API REST

As rotas são relativas a `/api`. O login retorna um JWT com validade de uma hora. Envie `Authorization: Bearer <token>` nos demais pedidos. Os corpos usam JSON.

| Método | Caminho | Campos de entrada |
| --- | --- | --- |
| POST | `/auth/login` | `email`, `password` |
| GET | `/dashboard` | — |
| GET | `/assets` | — |
| POST, PUT | `/assets`, `/assets/{id}` | `tag`, `name`, `category`, `status`, `employeeId` opcional |
| DELETE | `/assets/{id}` | — |
| GET | `/employees` | — |
| POST, PUT | `/employees`, `/employees/{id}` | `name`, `email`, `department` |
| DELETE | `/employees/{id}` | — |
| GET | `/tickets` | — |
| POST | `/tickets` | `title`, `description`, `priority`, `assetId` opcional para a equipe de TI |
| PATCH | `/tickets/{id}` | `status`, `resolution` obrigatória no encerramento |
| GET | `/maintenances` | — |
| POST | `/maintenances` | `assetId`, `performedOn` em `AAAA-MM-DD`, `description` |

Estados do ativo: `DISPONIVEL`, `EM_USO`, `MANUTENCAO` e `BAIXADO`. A prioridade do chamado pode ser `BAIXA`, `MEDIA` ou `ALTA`. Um chamado começa como `ABERTO`, pode passar para `EM_ATENDIMENTO` e termina como `ENCERRADO`.

A API usa 400 para validação, 401 para autenticação, 403 para autorização, 404 para registros ausentes e 409 para conflitos de estado ou de integridade.
