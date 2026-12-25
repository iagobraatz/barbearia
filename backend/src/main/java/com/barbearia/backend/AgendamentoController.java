package com.barbearia.backend;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;
import java.time.format.DateTimeParseException;
import java.util.*;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/agendamentos")
class AgendamentoController {
    record Novo(@NotNull Long clienteId, @NotNull Long barbeiroId, @NotNull Long servicoId,
                @NotNull LocalDateTime inicio) {}

    private final AgendamentoRepo repo;
    private final ClienteRepo clientes;
    private final BarbeiroRepo barbeiros;
    private final ServicoRepo servicos;

    AgendamentoController(AgendamentoRepo repo, ClienteRepo c, BarbeiroRepo b, ServicoRepo s) {
        this.repo = repo; clientes = c; barbeiros = b; servicos = s;
    }

    @GetMapping
    List<Agendamento> doDia(@RequestParam String dia) {
        var d = LocalDate.parse(dia);
        return repo.findByInicioGreaterThanEqualAndInicioLessThanOrderByInicio(
                d.atStartOfDay(), d.plusDays(1).atStartOfDay());
    }

    @PostMapping
    ResponseEntity<?> criar(@Valid @RequestBody Novo n) {
        if (n.inicio().isBefore(LocalDateTime.now().minusMinutes(15)))
            return Erros.resposta(400, "Não dá para agendar em um horário que já passou.");
        var a = new Agendamento();
        a.cliente = clientes.findById(n.clienteId()).orElseThrow();
        a.barbeiro = barbeiros.findById(n.barbeiroId()).orElseThrow();
        a.servico = servicos.findById(n.servicoId()).orElseThrow();
        a.precoCobrado = a.servico.preco;
        a.inicio = n.inicio();
        a.fim = n.inicio().plusMinutes(a.servico.duracaoMinutos);
        return ResponseEntity.ok(repo.save(a));
    }

    @PatchMapping("/{id}/{status:CONCLUIDO|CANCELADO}")
    ResponseEntity<?> mudar(@PathVariable Long id, @PathVariable String status) {
        var a = repo.findById(id).orElseThrow();
        if (!a.status.equals("AGENDADO"))
            return Erros.resposta(409, "Só dá para alterar um horário que ainda está agendado.");
        a.status = status;
        return ResponseEntity.ok(repo.save(a));
    }
}

@RestControllerAdvice
class Erros {
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Map<String, String>> conflito(DataIntegrityViolationException e) {
        var msg = String.valueOf(e.getMostSpecificCause().getMessage()).contains("sem_conflito")
                ? "Esse barbeiro já tem um horário nesse período."
                : "Não foi possível: o registro está em uso ou é inválido.";
        return resposta(409, msg);
    }

    // Disputas simultâneas pelo mesmo horário podem virar deadlock no PostgreSQL
    @ExceptionHandler(ConcurrencyFailureException.class)
    ResponseEntity<?> disputa() { return resposta(409, "Outro agendamento foi feito ao mesmo tempo. Tente de novo."); }

    @ExceptionHandler(NoSuchElementException.class)
    ResponseEntity<?> naoEncontrado() { return resposta(404, "Registro não encontrado."); }

    @ExceptionHandler({DateTimeParseException.class, MethodArgumentNotValidException.class,
            HttpMessageNotReadableException.class, MissingServletRequestParameterException.class})
    ResponseEntity<?> invalido() { return resposta(400, "Confira os dados informados."); }

    static ResponseEntity<Map<String, String>> resposta(int status, String msg) {
        return ResponseEntity.status(status).body(Map.of("erro", msg));
    }
}
