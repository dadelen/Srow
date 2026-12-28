package com.dalean.everthing.domain.classification

data class ProductEntities(
    val brand: String? = null,
    val brandAliasMatched: String? = null,
    val series: String? = null,
    val model: String? = null,
    val productType: String? = null,
    val matchedProductIconKey: String? = null,
    val matchedBrandIconKey: String? = null,
    val matchedSeriesIconKey: String? = null,
    val brandIsExclusive: Boolean = false,
    val productTypeScore: Int = 0,
    val seriesScore: Int = 0,
    val brandScore: Int = 0,
) {
    val isEmpty: Boolean
        get() = brand == null && series == null && model == null && productType == null
}

data class ClassificationCandidate(
    val primaryCategory: String,
    val subcategory: String?,
    val iconKey: String,
    val score: Int,
    val reasons: List<String>,
)

data class ProductClassification(
    val entities: ProductEntities,
    val candidates: List<ClassificationCandidate>,
    val best: ClassificationCandidate?,
    val margin: Int,
    val confidence: Float,
    val isAmbiguous: Boolean,
    val shouldAutoClassify: Boolean,
    val reason: String,
)
