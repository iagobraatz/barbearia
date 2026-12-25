package com.barbearia.backend;

import jakarta.persistence.*;

@Entity
public class Agendamento {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @ManyToOne(optional = false) public Cliente cliente;
    @ManyToOne(optional = false) public Barbeiro barbeiro;
    @ManyToOne(optional = false) public Servico servico;
    public java.time.LocalDateTime inicio;
    public java.time.LocalDateTime fim;
    public String status = "AGENDADO";
    public java.math.BigDecimal precoCobrado;
}
