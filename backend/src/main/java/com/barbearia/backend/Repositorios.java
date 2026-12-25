package com.barbearia.backend;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface ClienteRepo extends JpaRepository<Cliente, Long> {}
interface BarbeiroRepo extends JpaRepository<Barbeiro, Long> {}
interface ServicoRepo extends JpaRepository<Servico, Long> {}
interface UsuarioRepo extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByLogin(String login);
}
interface AgendamentoRepo extends JpaRepository<Agendamento, Long> {
    List<Agendamento> findByInicioGreaterThanEqualAndInicioLessThanOrderByInicio(LocalDateTime de, LocalDateTime ate);
}
