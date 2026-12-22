package com.coelhotechne.inventory_management_ctp.modules.globalClass.mapper;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface GenericMapper <E,R,Q>{
    E toEntity(Q request);
    R toResponse(E entity);

    default List<R>toResponseList(List<E>entities){return entities.stream().map(this::toResponse).toList();}
}
