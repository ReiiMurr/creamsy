package com.example.creamsy.util;

import com.example.creamsy.model.Item;
import com.example.creamsy.model.Product;

public class ModelConverter {
    
    public static Product itemToProduct(Item item) {
        Product product = new Product();
        product.setName(item.getName());
        product.setPrice(item.getPrice());
        product.setStock(item.getStock());
        product.setImageUrl(item.getImageUri());
        return product;
    }
    
    public static Item productToItem(Product product) {
        Item item = new Item(
            product.getName(),
            product.getPrice(),
            product.getStock(),
            product.getImageUrl() != null ? product.getImageUrl() : ""
        );
        return item;
    }
}
