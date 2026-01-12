package com.cosentino.test;

import static org.hamcrest.CoreMatchers.any;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import org.modelmapper.ModelMapper;

import com.cosentino.test.dto.ProductoDTO;
import com.cosentino.test.entities.Producto;
import com.cosentino.test.mapper.GenericMapper;
import com.cosentino.test.repository.ProductoRepository;
import com.cosentino.test.services.ProductoService;

@RunWith(MockitoJUnitRunner.class) 
public class ProductoServiceTest {

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private ProductoService productoService;

    private Producto producto;
    private ProductoDTO productoDTO;
    
    @Before
    public void setUp() {
    	ModelMapper modelMapper = new ModelMapper();

        new GenericMapper(modelMapper).init();
        producto = new Producto();
        producto.setId(1L);

        producto.setDescripcion("descripcion");
        producto.setPrecio(20.0);
        producto.setStock(10);

        productoDTO = new ProductoDTO();
        productoDTO.setDescripcion("descripcion");
        productoDTO.setPrecio(20.0);
        productoDTO.setStock(10);
    }
    
    @Test
    public void testFindAll() {
        final List<Producto> lista = new ArrayList<>();
        lista.add(producto);
        when(productoRepository.findAll()).thenReturn(lista);
        
        final List<ProductoDTO> resultado = productoService.findAll();
        assertNotNull(resultado);
    }
    
    @Test
    public void testFindById_Found() {
        when(productoRepository.findById(1L)).thenReturn(Optional.of(producto));
        final ProductoDTO resultado = productoService.findById(1L);

        assertNotNull(resultado);
    }

    @Test
    public void testFindById_NotFound() {
        when(productoRepository.findById(1L)).thenReturn(Optional.empty());

        final ProductoDTO resultado = productoService.findById(1L);
        assertNull(resultado);
    }
    
    @Test
    public void testSave() {
        when(productoRepository.save(Mockito.any(Producto.class))).thenReturn(producto);

        final ProductoDTO resultado = productoService.save(productoDTO);
        assertNotNull(resultado);
    }

    @Test
    public void testDelete_True() {
        when(productoRepository.existsById(1L)).thenReturn(true);
        doNothing().when(productoRepository).deleteById(1L);

        boolean resultado = productoService.delete(1L);

        assertTrue("Producto no eliminado",resultado);
        verify(productoRepository).deleteById(1L);
    }

    @Test
    public void delete_False() {
        when(productoRepository.existsById(1L)).thenReturn(false);
        boolean resultado = productoService.delete(1L);

        assertFalse("Producto no eliminado", resultado);
        verify(productoRepository, never()).deleteById(Mockito.anyLong());
    }
}

