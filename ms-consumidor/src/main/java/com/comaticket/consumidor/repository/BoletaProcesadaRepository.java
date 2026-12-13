package com.comaticket.consumidor.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.comaticket.consumidor.model.BoletaProcesada;

@Repository
public interface BoletaProcesadaRepository extends JpaRepository<BoletaProcesada, Long> {
}