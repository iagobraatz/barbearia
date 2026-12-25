package com.barbearia.backend;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
public class Servico {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @NotBlank @Size(max = 100) public String nome;
    @NotNull @PositiveOrZero public java.math.BigDecimal preco;
    @NotNull @Positive public Integer duracaoMinutos;
}
