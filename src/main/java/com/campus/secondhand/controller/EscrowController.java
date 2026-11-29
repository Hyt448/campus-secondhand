package com.campus.secondhand.controller;

import com.campus.secondhand.entity.Escrow;
import com.campus.secondhand.service.EscrowService;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/escrow")
public class EscrowController {
   
    private final EscrowService escrowService;
    public EscrowController(EscrowService escrowService) {
        this.escrowService = escrowService;
    }

    @GetMapping("/list")
    public List<Escrow> list(){
        return escrowService.list();
    }
    @GetMapping("/{id}")
    public Escrow getById(@PathVariable Long id){
        return escrowService.getById(id);
    }
    @PostMapping("/add")
    public boolean add(@RequestBody Escrow escrow){
        return escrowService.save(escrow);
    }
    @PutMapping("/update")
    public boolean update(@RequestBody Escrow escrow){
        return escrowService.updateById(escrow);
    }
    @DeleteMapping("/{id}")
    public boolean delete(@PathVariable Long id){
        return escrowService.removeById(id);
    }
}