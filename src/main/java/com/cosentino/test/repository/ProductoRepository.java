package com.cosentino.test.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cosentino.test.entities.Producto;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

}
