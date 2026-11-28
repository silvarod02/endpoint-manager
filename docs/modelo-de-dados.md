# Modelo de dados

```mermaid
erDiagram
    EMPLOYEES o|--o{ ASSETS : utiliza
    ACCOUNTS ||--o{ TICKETS : abre
    ASSETS o|--o{ TICKETS : relacionado
    ASSETS ||--o{ MAINTENANCES : recebe
    ACCOUNTS ||--o{ MAINTENANCES : registra

    ACCOUNTS {
        bigint id PK
        string name
        string email UK
        string password_hash
        string role
    }
    EMPLOYEES {
        bigint id PK
        string name
        string email UK
        string department
    }
    ASSETS {
        bigint id PK
        string tag UK
        string name
        string category
        string status
        bigint employee_id FK
    }
    TICKETS {
        bigint id PK
        string title
        string description
        string priority
        string status
        bigint requester_id FK
        bigint asset_id FK
        string resolution
        timestamptz created_at
        timestamptz closed_at
    }
    MAINTENANCES {
        bigint id PK
        bigint asset_id FK
        bigint technician_id FK
        date performed_on
        string description
    }
```

Contas representam usuários autenticados. Colaboradores representam pessoas às quais é possível atribuir equipamentos. Os vínculos de ativo a colaborador e de chamado a ativo são opcionais.
