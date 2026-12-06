package com.comaticket.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.comaticket.model.ResumenCompra;

@Repository
public interface ResumenCompraRepository extends JpaRepository<ResumenCompra, Long> {
}