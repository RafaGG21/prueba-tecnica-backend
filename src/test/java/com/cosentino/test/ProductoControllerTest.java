package com.cosentino.test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.test.web.servlet.MockMvc;

import com.cosentino.test.controllers.ProductoController;
import com.cosentino.test.dto.ProductoDTO;
import com.cosentino.test.services.ProductoService;
import com.fasterxml.jackson.databind.ObjectMapper;

@RunWith(SpringRunner.class)
@WebMvcTest(ProductoController.class)
public class ProductoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductoService productoService;

    @Autowired
    private ObjectMapper objectMapper;

    private ProductoDTO productoDTO;

    @Before
    public void setUp() {
        productoDTO = new ProductoDTO();
        productoDTO.setDescripcion("Producto Test");
        productoDTO.setPrecio(50.0);
        productoDTO.setStock(20);
    }

    @Test
    public void testListarProductos_Ok() throws Exception {
        List<ProductoDTO> lista = new ArrayList<>();
        lista.add(productoDTO);
        
        when(productoService.findAll()).thenReturn(lista);

        mockMvc.perform(get("/api/productos/todos"))
                .andExpect(status().isOk());
    }

    @Test
    public void testListarProductos_NoContent() throws Exception {
        when(productoService.findAll()).thenReturn(new ArrayList<>());

        mockMvc.perform(get("/api/productos/todos"))
                .andExpect(status().isNoContent());
    }

    @Test
    public void testObtenerProducto_Found() throws Exception {
        when(productoService.findById(1L)).thenReturn(productoDTO);

        mockMvc.perform(get("/api/productos/1"))
                .andExpect(status().isOk());
    }

    @Test
    public void testObtenerProducto_NotFound() throws Exception {
        when(productoService.findById(1L)).thenReturn(null);

        mockMvc.perform(get("/api/productos/1"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void testGuardarProducto_Created() throws Exception {
        when(productoService.save(any(ProductoDTO.class))).thenReturn(productoDTO);

        mockMvc.perform(post("/api/productos/crear")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(productoDTO)))
                .andExpect(status().isCreated());
    }

    @Test
    public void testActualizarProducto_Ok() throws Exception {
        when(productoService.update(eq(1L), any(ProductoDTO.class))).thenReturn(productoDTO);

        mockMvc.perform(put("/api/productos/actualizar/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(productoDTO)))
                .andExpect(status().isOk());
    }

    @Test
    public void testEliminarProducto_NoContent() throws Exception {
        when(productoService.delete(1L)).thenReturn(true);

        mockMvc.perform(delete("/api/productos/eliminar/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    public void testEliminarProducto_NotFound() throws Exception {
        when(productoService.delete(1L)).thenReturn(false);

        mockMvc.perform(delete("/api/productos/eliminar/1"))
                .andExpect(status().isNotFound());
    }
}