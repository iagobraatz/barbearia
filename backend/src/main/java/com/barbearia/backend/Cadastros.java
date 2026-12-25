package com.barbearia.backend;

import jakarta.validation.Valid;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.web.bind.annotation.*;

abstract class Crud<T> {
    private final JpaRepository<T, Long> repo;
    Crud(JpaRepository<T, Long> repo) { this.repo = repo; }

    abstract void definirId(T item, Long id);

    @GetMapping public List<T> listar() { return repo.findAll(Sort.by("nome", "id")); }
    @PostMapping public T criar(@Valid @RequestBody T item) {
        definirId(item, null);
        return repo.save(item);
    }
    @PutMapping("/{id}") public T atualizar(@PathVariable Long id, @Valid @RequestBody T item) {
        if (!repo.existsById(id)) throw new NoSuchElementException();
        definirId(item, id);
        return repo.save(item);
    }
    @DeleteMapping("/{id}") public void excluir(@PathVariable Long id) {
        if (!repo.existsById(id)) throw new NoSuchElementException();
        repo.deleteById(id);
    }
}

@RestController @RequestMapping("/api/clientes")
class ClienteController extends Crud<Cliente> { ClienteController(ClienteRepo r) { super(r); }
    void definirId(Cliente item, Long id) { item.id = id; }
}

@RestController @RequestMapping("/api/barbeiros")
class BarbeiroController extends Crud<Barbeiro> { BarbeiroController(BarbeiroRepo r) { super(r); }
    void definirId(Barbeiro item, Long id) { item.id = id; }
}

@RestController @RequestMapping("/api/servicos")
class ServicoController extends Crud<Servico> { ServicoController(ServicoRepo r) { super(r); }
    void definirId(Servico item, Long id) { item.id = id; }
}
