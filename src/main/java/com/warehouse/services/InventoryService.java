package com.warehouse.services;

import com.warehouse.models.Operation;
import com.warehouse.models.OperationType;
import com.warehouse.models.Product;
import com.warehouse.repositories.OperationRepository;
import com.warehouse.repositories.ProductRepository;

import java.time.LocalDateTime;
import java.util.List;

// Складской сервис: приход, расход, корректировка остатков
public class InventoryService {

    private final ProductRepository productRepository = new ProductRepository();
    private final OperationRepository operationRepository = new OperationRepository();

    public void registerIncome(int productId, int qty, int userId) {
        Product product = requireProduct(productId);
        if (qty <= 0) {
            throw new IllegalArgumentException("Количество должно быть больше нуля");
        }
        productRepository.updateQuantity(productId, product.getQuantity() + qty);
        operationRepository.save(new Operation(0, OperationType.INCOME.name(),
                productId, qty, LocalDateTime.now(), userId));
    }

    public void registerExpense(int productId, int qty, int userId) {
        Product product = requireProduct(productId);
        if (qty <= 0) {
            throw new IllegalArgumentException("Количество должно быть больше нуля");
        }
        if (product.getQuantity() < qty) {
            throw new IllegalArgumentException("Недостаточно товара на складе. Остаток: "
                    + product.getQuantity() + " " + product.getUnit());
        }
        productRepository.updateQuantity(productId, product.getQuantity() - qty);
        operationRepository.save(new Operation(0, OperationType.EXPENSE.name(),
                productId, qty, LocalDateTime.now(), userId));
    }

    public void adjustStock(int productId, int newQty, int userId) {
        requireProduct(productId);
        if (newQty < 0) {
            throw new IllegalArgumentException("Остаток не может быть отрицательным");
        }
        productRepository.updateQuantity(productId, newQty);
        operationRepository.save(new Operation(0, OperationType.ADJUSTMENT.name(),
                productId, newQty, LocalDateTime.now(), userId));
    }

    public List<Product> findAllProducts() {
        return productRepository.findAll();
    }

    private Product requireProduct(int productId) {
        Product product = productRepository.findById(productId);
        if (product == null) {
            throw new IllegalArgumentException("Товар с id=" + productId + " не найден");
        }
        return product;
    }
}