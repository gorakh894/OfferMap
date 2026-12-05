package com.offermap.category;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class CategorySeedInitializer implements CommandLineRunner {

    private final CategoryRepository categoryRepository;

    @Override
    public void run(String... args) {
        List<Category> defaults = List.of(
                cat("Fashion & Apparel", "fashion-apparel", "Clothing, ethnic wear, casual fashion, and seasonal collections", "Shirt", 1),
                cat("Food & Dining", "food-dining", "Restaurants, cafes, bakeries, street food, and family dining deals", "UtensilsCrossed", 2),
                cat("Electronics & Gadgets", "electronics-gadgets", "Smartphones, laptops, appliances, and accessories", "Smartphone", 3),
                cat("Groceries & Supermarkets", "groceries-supermarkets", "Daily essentials, fresh produce, and supermarket bundles", "ShoppingBasket", 4),
                cat("Beauty & Wellness", "beauty-wellness", "Salons, spas, skincare, cosmetics, and grooming", "Sparkles", 5),
                cat("Footwear & Bags", "footwear-bags", "Shoes, sneakers, sandals, handbags, and luggage", "Footprints", 6),
                cat("Home & Living", "home-living", "Furniture, decor, kitchenware, and home essentials", "Sofa", 7),
                cat("Jewellery & Watches", "jewellery-watches", "Fine jewellery, fashion accessories, and timepieces", "Gem", 8),
                cat("Sports & Fitness", "sports-fitness", "Sportswear, gym memberships, and fitness gear", "Dumbbell", 9),
                cat("Books & Stationery", "books-stationery", "Bookstores, school supplies, art materials, and gifts", "BookOpen", 10)
        );
        int added = 0;
        for (Category c : defaults) {
            if (categoryRepository.findBySlug(c.getSlug()).isEmpty()) {
                categoryRepository.save(c);
                added++;
            }
        }
        if (added > 0) {
            log.info("Initialized {} default OfferMap categories in MongoDB", added);
        }
    }

    private Category cat(String name, String slug, String desc, String icon, int order) {
        return Category.builder()
                .name(name)
                .slug(slug)
                .description(desc)
                .iconName(icon)
                .displayOrder(order)
                .active(true)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }
}
