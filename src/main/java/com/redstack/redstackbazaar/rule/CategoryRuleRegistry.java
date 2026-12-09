package com.redstack.redstackbazaar.rule;


import com.redstack.redstackbazaar.enums.Category;
import org.springframework.stereotype.Component;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class CategoryRuleRegistry {

    private final Map<Category, CategoryRule> rules =
            new EnumMap<>(Category.class);

    public CategoryRuleRegistry(List<CategoryRule> implementations) {
        for (CategoryRule rule : implementations) {
            rules.put(rule.getCategory(), rule);
        }
    }

    public CategoryRule getRule(Category category) {
        return rules.get(category);
    }
}

