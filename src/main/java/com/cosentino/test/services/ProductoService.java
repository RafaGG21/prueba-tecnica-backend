package com.cosentino.test.services;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.cosentino.test.dto.ProductoDTO;
import com.cosentino.test.entities.Producto;
import com.cosentino.test.mapper.GenericMapper;
import com.cosentino.test.repository.ProductoRepository;

@Service
public class ProductoService {

    private final ProductoRepository productoRepository;

    public ProductoService(ProductoRepository productoRepository) {
        this.productoRepository = productoRepository;
    }

    public List<ProductoDTO> findAll() {
     List<ProductoDTO> listaProductosDto = new ArrayList<>();
    	List<Producto> listaProductos;
		try {
			listaProductos = productoRepository.findAll();
			if (!listaProductos.isEmpty()) {
	    		listaProductosDto = listaProductos.stream().map(
	            		producto -> GenericMapper.map(producto, ProductoDTO.class))
	            		.collect(Collectors.toList());
	    	}
	    
		} catch (Exception e) {
			e.printStackTrace();
		} 
    
    	return listaProductosDto;
    }

    public ProductoDTO findById(Long id) {
    	ProductoDTO productoDto = null;
    	try {
    		final Optional<Producto> opProducto = productoRepository.findById(id);
			if (opProducto.isPresent()) {
				productoDto = GenericMapper.map(opProducto.get(), ProductoDTO.class);
	    	}
	    
		} catch (Exception e) {
			e.printStackTrace();
		} 
        return productoDto;
    }

    public ProductoDTO save(ProductoDTO productoDto) {
    	ProductoDTO productoGuardado = null;
        try {
            final Producto entidad = GenericMapper.map(productoDto, Producto.class);
            final Producto guardado = productoRepository.save(entidad);
            productoGuardado = GenericMapper.map(guardado, ProductoDTO.class);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return productoGuardado;
    }
    
    public ProductoDTO update(Long id, ProductoDTO productoDto) {
    	ProductoDTO productoActualizado = null;
        try {
            if (productoRepository.existsById(id)) {
                final Producto entidad = GenericMapper.map(productoDto, Producto.class);
                final Producto actualizado = productoRepository.save(entidad);
                productoActualizado = GenericMapper.map(actualizado, ProductoDTO.class);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return productoActualizado;
    }

    public boolean delete(Long id) {
    	boolean isDeleted = false;
        try {
            if (productoRepository.existsById(id)) {
                productoRepository.deleteById(id);
                isDeleted = true;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return isDeleted;
    }
}