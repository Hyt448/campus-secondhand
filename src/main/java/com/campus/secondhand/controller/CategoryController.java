package com.campus.secondhand.controller;

import com.campus.secondhand.entity.Category;
import com.campus.secondhand.service.CategoryService;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/category")
public class CategoryController {
    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }


    @GetMapping("/list")
    public List<Category> list(){
        return categoryService.list();
    }
}
