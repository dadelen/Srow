package com.dalean.everthing.domain

import com.dalean.everthing.domain.classification.ProductClassifier

/**
 * Resolves a fine-grained subcategory forward from the item name first.
 * Only falls back to an explicitly chosen iconKey when the name itself does not yield a subcategory.
 */
object ItemSubcategoryMatcher {

    fun resolve(iconKey: String?, name: String): String? {
        val classified = ProductClassifier.classify(name)
        if (classified.shouldAutoClassify) {
            classified.best?.subcategory?.let { return it }
        }
        return ProductClassifier.subcategoryForIconKey(iconKey)
    }
}
