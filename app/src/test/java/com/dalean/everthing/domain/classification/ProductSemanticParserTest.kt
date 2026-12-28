package com.dalean.everthing.domain.classification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductSemanticParserTest {

    @Test
    fun distinguishesCupCleaningBrushFromCupBody() {
        val parsed = ProductSemanticParser.parse("保温杯盖缝隙清洗刷洗杯子神器")
        assertEquals("清洗刷", parsed.coreProduct)
        assertEquals(ProductRelation.CLEANING_TOOL_FOR, parsed.relation)
        assertTrue(parsed.applicableObject?.contains("保温杯") == true)
        assertTrue(parsed.isAccessoryOrTool)

        val classified = ProductClassifier.classify("保温杯盖缝隙清洗刷洗杯子神器")
        assertTrue(classified.shouldAutoClassify)
        assertEquals("家居生活", classified.best?.primaryCategory)
        assertEquals("清洁工具", classified.best?.subcategory)
    }

    @Test
    fun distinguishesBikeKickstandAccessoryFromBikeHost() {
        val parsed = ProductSemanticParser.parse("适用迪卡侬st100st120脚撑中置")
        assertEquals("脚撑", parsed.coreProduct)
        assertEquals(ProductRelation.APPLICABLE_TO, parsed.relation)
        assertNull(parsed.brand)
        assertTrue(parsed.applicableObject?.contains("迪卡侬") == true)
        assertTrue(parsed.isAccessoryOrTool)

        val classified = ProductClassifier.classify("适用迪卡侬st100st120脚撑中置")
        assertTrue(classified.shouldAutoClassify)
        assertEquals("运动户外", classified.best?.primaryCategory)
        assertEquals("骑行配件", classified.best?.subcategory)
    }

    @Test
    fun parsesStorageCardWithGluedCapacityAndSpeed() {
        val parsed = ProductSemanticParser.parse("闪迪 ultra 128G 140mb/s")
        assertEquals("闪迪", parsed.brand)
        assertEquals("Ultra", parsed.series)
        assertEquals("存储卡", parsed.coreProduct)
        assertTrue("128GB" in parsed.specifications)

        val classified = ProductClassifier.classify("闪迪 ultra 128G 140mb/s")
        assertTrue(classified.shouldAutoClassify)
        assertEquals("数码电子", classified.best?.primaryCategory)
        assertEquals("存储网络", classified.best?.subcategory)
        assertEquals("ic_sd_card", classified.best?.iconKey)
    }

    @Test
    fun returnsUnknownForAmbiguousOrTruncatedItemsInsteadOfGuessing() {
        val unknown = ProductClassifier.classify("七鲜 三重奏意式拼...")
        assertFalse(unknown.shouldAutoClassify)
        assertNull(unknown.best)

        val unknownAccessory = ProductClassifier.classify("适用苹果16Pro神秘小件")
        assertFalse(unknownAccessory.shouldAutoClassify)
        assertNull(unknownAccessory.best)
    }

    @Test
    fun extractsExplicitCameraBatteryAccessory() {
        val parsed = ProductSemanticParser.parse("索尼相机电池 NP-FZ100")
        assertNotNull(parsed.coreProduct)
        assertEquals("相机电池", parsed.coreProduct)
        assertTrue(parsed.isAccessoryOrTool)

        val classified = ProductClassifier.classify("索尼相机电池 NP-FZ100")
        assertEquals("数码电子", classified.best?.primaryCategory)
        assertEquals("摄影器材", classified.best?.subcategory)
    }
}
