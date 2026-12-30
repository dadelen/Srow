package com.dalean.everthing.domain

import com.dalean.everthing.data.model.CategoryEntity
import com.dalean.everthing.domain.classification.ProductClassifier

data class AutoMatchResult(
    val iconKey: String,
    val categoryId: Long?,
    val groupName: String,
    val subcategory: String? = null,
    val confidence: Float = 1f,
)

/**
 * Compatibility facade delegating to the forward [ProductClassifier].
 * Returns null when the input is blank, unmatched, or ambiguous.
 */
object ItemAutoMatcher {

    fun match(itemName: String, categories: List<CategoryEntity>): AutoMatchResult? {
        val result = ProductClassifier.classify(itemName)
        if (!result.shouldAutoClassify) return null
        val best = result.best ?: return null
        val categoryId = ProductClassifier.resolveCategoryId(
            groupName = best.primaryCategory,
            categories = categories,
            subcategory = best.subcategory,
        )
        return AutoMatchResult(
            iconKey = best.iconKey,
            categoryId = categoryId,
            groupName = best.primaryCategory,
            subcategory = best.subcategory,
            confidence = result.confidence,
        )
    }
}
