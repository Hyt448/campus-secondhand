package com.campus.secondhand.controller;

import com.campus.secondhand.entity.Cart;
import com.campus.secondhand.service.CartService;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;
    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping("/list")
    public List<Cart> list(){
        return cartService.list();
    }
    @GetMapping("/{id}")
    public Cart getById(@PathVariable Long id){
        return cartService.getById(id);
    }
    @PostMapping("/add")
    public boolean add(@RequestBody Cart cart){
        return cartService.save(cart);
    }
    @PutMapping("/update")
    public boolean update(@RequestBody Cart cart){
        return cartService.updateById(cart);
    }
    @DeleteMapping("/{id}")
    public boolean delete(@PathVariable Long id){
        return cartService.removeById(id);
    }
    /**
     * 根据用户id查询该用户购物车
     * GET /api/cart/listByUserId?userId=1
     */
    @GetMapping("/listByUserId")
    public List<Cart> listByUserId(@RequestParam Long userId){
        LambdaQueryWrapper<Cart> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Cart::getUserId, userId);
        return cartService.list(wrapper);
    }

    /**
     * 加入购物车（存在就数量+1，不重复新增）
     * POST /api/cart/addPlus
     * body: {"userId":1,"productId":2,"num":1}
     */
    @PostMapping("/addPlus")
    public boolean addPlus(@RequestBody Cart cart){
        LambdaQueryWrapper<Cart> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Cart::getUserId, cart.getUserId())
                .eq(Cart::getProductId, cart.getProductId());
        Cart oldCart = cartService.getOne(wrapper);
        if(oldCart != null){
            oldCart.setNum(oldCart.getNum() + cart.getNum());
            return cartService.updateById(oldCart);
        }else{
            return cartService.save(cart);
        }
    }
}
