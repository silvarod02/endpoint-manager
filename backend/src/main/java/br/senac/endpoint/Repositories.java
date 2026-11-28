package br.senac.endpoint;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface Accounts extends JpaRepository<Account, Long> {
    Optional<Account> findByEmail(String email);
}
interface Employees extends JpaRepository<Employee, Long> {}
interface Assets extends JpaRepository<Asset, Long> {
    long countByStatus(AssetStatus status);
}
interface Tickets extends JpaRepository<Ticket, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select t from Ticket t where t.id = :id")
    Optional<Ticket> findForUpdate(@org.springframework.data.repository.query.Param("id") Long id);
    List<Ticket> findByRequesterIdOrderByIdDesc(Long id);
    List<Ticket> findAllByOrderByIdDesc();
    long countByStatusNot(TicketStatus status);
    long countByRequesterIdAndStatusNot(Long id, TicketStatus status);
}
interface Maintenances extends JpaRepository<Maintenance, Long> {
    List<Maintenance> findAllByOrderByPerformedOnDescIdDesc();
}
