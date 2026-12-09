package br.com.pedidos.api.orcamento.adapter.out.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface TransacaoJpaRepository extends JpaRepository<TransacaoJpaEntity, UUID> {

}
