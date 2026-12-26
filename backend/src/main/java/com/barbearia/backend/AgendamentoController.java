package com.barbearia.backend;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/agendamentos")
class AgendamentoController {
    private static final LocalTime ABERTURA = LocalTime.of(9, 0);
    private static final LocalTime FECHAMENTO = LocalTime.of(19, 0);
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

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
        return agenda(LocalDate.parse(dia));
    }

    @GetMapping("/horarios")
    List<String> horarios(@RequestParam String dia, @RequestParam Long barbeiroId,
                          @RequestParam Long servicoId, @RequestParam(required = false) Long ignorar) {
        var d = LocalDate.parse(dia);
        if (!barbeiros.existsById(barbeiroId)) throw new NoSuchElementException();
        var duracao = servicos.findById(servicoId).orElseThrow().duracaoMinutos;
        var ocupados = agenda(d).stream().filter(a -> a.barbeiro.id.equals(barbeiroId)
                && !a.status.equals("CANCELADO") && !a.id.equals(ignorar)).toList();
        var livres = new ArrayList<String>();
        for (var hora = d.atTime(ABERTURA); !hora.plusMinutes(duracao).isAfter(d.atTime(FECHAMENTO));
             hora = hora.plusMinutes(15)) {
            var inicio = hora;
            var fim = hora.plusMinutes(duracao);
            if (problema(inicio, fim) == null
                    && ocupados.stream().noneMatch(a -> inicio.isBefore(a.fim) && fim.isAfter(a.inicio)))
                livres.add(inicio.toLocalTime().toString());
        }
        return livres;
    }

    @PostMapping
    ResponseEntity<?> criar(@Valid @RequestBody Novo n) {
        return salvar(new Agendamento(), n);
    }

    @PutMapping("/{id}")
    ResponseEntity<?> reagendar(@PathVariable Long id, @Valid @RequestBody Novo n) {
        var a = repo.findById(id).orElseThrow();
        if (!a.status.equals("AGENDADO")) return naoAgendado();
        return salvar(a, n);
    }

    @PatchMapping("/{id}/{status:CONCLUIDO|CANCELADO}")
    ResponseEntity<?> mudar(@PathVariable Long id, @PathVariable String status) {
        var a = repo.findById(id).orElseThrow();
        if (!a.status.equals("AGENDADO")) return naoAgendado();
        a.status = status;
        return ResponseEntity.ok(repo.save(a));
    }

    private ResponseEntity<?> salvar(Agendamento a, Novo n) {
        var servico = servicos.findById(n.servicoId()).orElseThrow();
        var fim = n.inicio().plusMinutes(servico.duracaoMinutos);
        var problema = problema(n.inicio(), fim);
        if (problema != null) return Erros.resposta(400, problema);
        // Mantém o preço combinado se o serviço não mudou
        if (a.servico == null || !a.servico.id.equals(servico.id)) a.precoCobrado = servico.preco;
        a.servico = servico;
        a.cliente = clientes.findById(n.clienteId()).orElseThrow();
        a.barbeiro = barbeiros.findById(n.barbeiroId()).orElseThrow();
        a.inicio = n.inicio();
        a.fim = fim;
        return ResponseEntity.ok(repo.save(a));
    }

    private List<Agendamento> agenda(LocalDate d) {
        return repo.findByInicioGreaterThanEqualAndInicioLessThanOrderByInicio(
                d.atStartOfDay(), d.plusDays(1).atStartOfDay());
    }

    private String problema(LocalDateTime inicio, LocalDateTime fim) {
        if (inicio.isBefore(LocalDateTime.now(FUSO).minusMinutes(15)))
            return "Não dá para agendar em um horário que já passou.";
        if (inicio.getDayOfWeek() == DayOfWeek.SUNDAY)
            return "A barbearia não abre aos domingos.";
        if (inicio.toLocalTime().isBefore(ABERTURA) || fim.isAfter(inicio.toLocalDate().atTime(FECHAMENTO)))
            return "Fora do expediente: das 9h às 19h.";
        return null;
    }

    private ResponseEntity<?> naoAgendado() {
        return Erros.resposta(409, "Só dá para alterar um horário que ainda está agendado.");
    }
}
