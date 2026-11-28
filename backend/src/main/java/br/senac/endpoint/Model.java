package br.senac.endpoint;

import jakarta.persistence.*;
import java.time.*;

enum Role { ADMIN, TECNICO, SOLICITANTE }
enum AssetStatus { DISPONIVEL, EM_USO, MANUTENCAO, BAIXADO }
enum Priority { BAIXA, MEDIA, ALTA }
enum TicketStatus { ABERTO, EM_ATENDIMENTO, ENCERRADO }

@MappedSuperclass
abstract class Identified {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
}

@Entity @Table(name = "accounts")
class Account extends Identified {
    String name;
    String email;
    String passwordHash;
    @Enumerated(EnumType.STRING) Role role;
}

@Entity @Table(name = "employees")
class Employee extends Identified {
    String name;
    String email;
    String department;
}

@Entity @Table(name = "assets")
class Asset extends Identified {
    String tag;
    String name;
    String category;
    @Enumerated(EnumType.STRING) AssetStatus status;
    @ManyToOne Employee employee;
}

@Entity @Table(name = "tickets")
class Ticket extends Identified {
    String title;
    String description;
    @Enumerated(EnumType.STRING) Priority priority;
    @Enumerated(EnumType.STRING) TicketStatus status;
    @ManyToOne Account requester;
    @ManyToOne Asset asset;
    String resolution;
    Instant createdAt;
    Instant closedAt;
}

@Entity @Table(name = "maintenances")
class Maintenance extends Identified {
    @ManyToOne Asset asset;
    @ManyToOne Account technician;
    LocalDate performedOn;
    String description;
}
