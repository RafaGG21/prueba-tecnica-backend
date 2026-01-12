package com.cosentino.test.mapper;

import javax.annotation.PostConstruct;

import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class GenericMapper {

    private static ModelMapper modelMapperStatic;

    @Autowired
    private ModelMapper modelMapper;

    public GenericMapper(ModelMapper modelMapper2) {}

	@PostConstruct
    public void init() { 
        modelMapperStatic = this.modelMapper;
    }

    public static <S, T> T map(S source, Class<T> targetClass) {
        if (source == null) return null;
        
        if (modelMapperStatic == null) {
            modelMapperStatic = new ModelMapper();
        }
        
        return modelMapperStatic.map(source, targetClass);
    }
}