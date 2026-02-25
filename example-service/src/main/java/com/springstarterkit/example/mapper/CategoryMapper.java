package com.springstarterkit.example.mapper;

import com.springstarterkit.example.dto.response.CategoryResponse;
import com.springstarterkit.example.entity.Category;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CategoryMapper {

    CategoryResponse toCategoryResponse(Category category);
}
