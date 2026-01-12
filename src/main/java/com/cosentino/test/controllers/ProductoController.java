package com.cosentino.test.controllers;

import java.util.List;

import javax.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cosentino.test.dto.ProductoDTO;
import com.cosentino.test.services.ProductoService;

@RestController
@RequestMapping("/api/productos")
@CrossOrigin(origins = "http://localhost:4200")
public class ProductoController {

    private final ProductoService productoService;

    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping("/todos")
    public ResponseEntity<List<ProductoDTO>> listarProductos() {
        List<ProductoDTO> listaProductos = productoService.findAll();
        return listaProductos.isEmpty() ? new ResponseEntity<>(HttpStatus.NO_CONTENT) 
                               : new ResponseEntity<>(listaProductos, HttpStatus.OK);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductoDTO> obtenerProducto(@PathVariable Long id) {
    	final ProductoDTO productoDto = productoService.findById(id);
        return productoDto != null ? new ResponseEntity<>(productoDto, HttpStatus.OK) 
                           : new ResponseEntity<>(HttpStatus.NOT_FOUND);
    }

    @PostMapping("/crear")
    public ResponseEntity<ProductoDTO> guardarProducto(@Valid @RequestBody ProductoDTO dto) {
        final ProductoDTO nuevoProducto = productoService.save(dto);
        return nuevoProducto != null ? new ResponseEntity<>(nuevoProducto, HttpStatus.CREATED) 
                             : new ResponseEntity<>(HttpStatus.BAD_REQUEST);
    }

    @PutMapping("/actualizar/{id}")
    public ResponseEntity<ProductoDTO> actualizarProducto(@PathVariable Long id, @RequestBody ProductoDTO dto) {
    	final ProductoDTO actualizadoProducto = productoService.update(id, dto);
        return actualizadoProducto != null ? new ResponseEntity<>(actualizadoProducto, HttpStatus.OK) 
                                   : new ResponseEntity<>(HttpStatus.NOT_FOUND);
    }

    @DeleteMapping("/eliminar/{id}")
    public ResponseEntity<Void> eliminarProducto(@PathVariable Long id) {
        return productoService.delete(id) ? new ResponseEntity<>(HttpStatus.NO_CONTENT) 
                                          : new ResponseEntity<>(HttpStatus.NOT_FOUND);
    }
}