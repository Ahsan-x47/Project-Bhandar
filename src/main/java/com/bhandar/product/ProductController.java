package com.bhandar.product;

import com.bhandar.auth.AuthController;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping
    public List<Product> list(@RequestParam(defaultValue = "") String query,
                              @RequestParam(defaultValue = "false") boolean includeInactive,
                              HttpSession session) {
        AuthController.current(session);
        return service.search(query, includeInactive);
    }

    @PostMapping
    public Product create(@Valid @RequestBody ProductRequest request, HttpSession session) {
        return service.create(request, AuthController.current(session));
    }

    @PutMapping("/{id}")
    public Product update(@PathVariable long id, @Valid @RequestBody ProductRequest request, HttpSession session) {
        return service.update(id, request, AuthController.current(session));
    }

    @DeleteMapping("/{id}")
    public void deactivate(@PathVariable long id, HttpSession session) {
        service.deactivate(id, AuthController.current(session));
    }

    @PostMapping("/{id}/restock")
    public Product restock(@PathVariable long id, @Valid @RequestBody ProductService.RestockRequest request,
                           HttpSession session) {
        return service.restock(id, request, AuthController.current(session));
    }
}