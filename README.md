# Endpoint Manager

MVP de gestão de ativos e serviços de TI para pequenas e médias empresas. Projeto Integrador do quinto semestre de Análise e Desenvolvimento de Sistemas do Centro Universitário Senac.

## Requisitos

- JDK 21 com `JAVA_HOME` apontando para o JDK.
- Node.js 22.12+ com npm.
- PostgreSQL em execução.
- Git e VS Code, opcionais para a execução.

A API usa Java 21, Spring Boot 3.5, Spring Security, JWT, Spring Data JPA e Flyway. A interface usa React, Vite, Tailwind CSS e Lucide React. O Maven Wrapper baixa a versão definida no projeto na primeira execução.

## Execução no Windows

Se o JDK 21 e o Node.js portáteis estiverem disponíveis em `.runtime`, execute este bloco a partir da raiz do workspace em cada terminal que precisar dessas ferramentas:

```powershell
$env:JAVA_HOME = (Get-ChildItem .runtime/java -Directory | Select-Object -First 1).FullName
$nodeBin = (Get-ChildItem .runtime/node -Directory | Select-Object -First 1).FullName
$env:Path = "$env:JAVA_HOME\bin;$nodeBin;$env:Path"
```

Em um terminal `psql` conectado como administrador ao banco `postgres`, execute `\i database/bootstrap.sql` a partir da raiz do projeto. O [script de criação](database/bootstrap.sql) solicita a senha do papel `endpoint_manager`. No PowerShell, configure o back-end a partir da raiz do projeto:

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5432/endpoint_manager'
$env:DB_USER = 'endpoint_manager'
$env:DB_PASSWORD = Read-Host 'Senha do papel endpoint_manager' -MaskInput
$bytes = [byte[]]::new(32)
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$env:DEMO_ENABLED = 'true'
cd backend
.\mvnw.cmd spring-boot:run
```

O comando `Read-Host -MaskInput` requer PowerShell 7. No Windows PowerShell 5.1, use `$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Senha do banco' -AsSecureString)).Password`.

Em outro terminal, partindo da raiz:

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```

Abra `http://localhost:5173`. O Vite encaminha `/api` para o back-end em `http://localhost:8080`. O Flyway executa as migrações na inicialização.

## Demonstração

Em um banco sem contas, `DEMO_ENABLED=true` cria os registros fictícios e as três contas abaixo. A senha fictícia comum é `EndpointDemo2026!`.

| Perfil | E-mail |
| --- | --- |
| Administrador | `admin@demo.test` |
| Técnico | `tecnico@demo.test` |
| Solicitante | `solicitante@demo.test` |

Use um banco exclusivo para a demonstração. Em um banco novo sem dados fictícios, mantenha `DEMO_ENABLED=false` e informe `ADMIN_EMAIL` e `ADMIN_PASSWORD` no primeiro início para criar a conta inicial.

## Permissões

| Operação | Administrador | Técnico | Solicitante |
| --- | --- | --- | --- |
| Dashboard | Indicadores gerais | Indicadores gerais | Chamados próprios ativos |
| Ativos | Consultar, cadastrar, editar e excluir | Consultar, cadastrar e editar | — |
| Colaboradores | Consultar, cadastrar, editar e excluir | Consultar | — |
| Chamados | Consultar todos, abrir e atualizar | Consultar todos, abrir e atualizar | Abrir e acompanhar os próprios |
| Manutenções | Consultar e registrar | Consultar e registrar | — |

Ativos em uso exigem vínculo com um colaborador. As chaves estrangeiras preservam o histórico quando há chamados ou manutenções associados a um ativo. O encerramento de um chamado exige uma resolução.

## Testes e builds

```powershell
# A partir de backend/
.\mvnw.cmd verify

# A partir de frontend/
npm.cmd test
npm.cmd run build
```

Os testes da API usam H2 em modo de compatibilidade com PostgreSQL e aplicam a mesma migração Flyway. Os testes do front-end verificam o envio do JWT e o tratamento de respostas HTTP.

## Documentação

- [Protótipo navegável](docs/prototipo/index.html). Abra o arquivo após clonar ou baixar o projeto.

- [Modelo de dados em Mermaid](docs/modelo-de-dados.md)
- [Rotas da API](docs/api.md)
- [Criação do banco local](database/bootstrap.sql)
