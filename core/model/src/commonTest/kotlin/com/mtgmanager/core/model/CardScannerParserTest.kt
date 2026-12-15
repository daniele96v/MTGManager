package com.mtgmanager.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CardScannerParserTest {

    @Test
    fun stripsTrailingManaNoiseFromCardTitle() {
        val result = CardScannerParser.extractCandidates(
            topLines = listOf("Sol Ring 1", "Artifact"),
            bottomLines = listOf("R 0231", "CMR • EN", "TM & © 2020 Wizards of the Coast"),
        )
        assertTrue(result.titleCandidates.first().equals("Sol Ring", ignoreCase = true))
        assertEquals("CMR", result.setCodeHint)
        assertEquals("231", result.collectorNumberHint)
    }

    @Test
    fun handlesComplexCommanderNamesAndCollectorFractions() {
        val result = CardScannerParser.extractCandidates(
            topLines = listOf("Y’shtola, Night’s Blessed 1WUB", "Legendary Creature — Cat Warlock"),
            bottomLines = listOf("0007/0215", "FIC · EN"),
        )
        assertEquals("Y'shtola, Night's Blessed", result.titleCandidates.first())
        assertEquals("FIC", result.setCodeHint)
        assertEquals("7", result.collectorNumberHint)
    }

    @Test
    fun similarityHandlesDiacriticsAndDoubleFacedCards() {
        val dfcScore = CardScannerParser.similarityScore("Delver of Secrets", "Delver of Secrets // Insectile Aberration")
        assertTrue(dfcScore >= 0.99, "Expected front-face exact match, got $dfcScore")

        val typoScore = CardScannerParser.similarityScore("Lightnlng Bolt", "Lightning Bolt")
        assertTrue(typoScore >= 0.80, "Expected minor OCR typo to still score high, got $typoScore")

        val unrelatedScore = CardScannerParser.similarityScore("Wizards of Coast", "Black Lotus")
        assertTrue(unrelatedScore < 0.4, "Expected unrelated text to score low, got $unrelatedScore")
    }

    @Test
    fun handlesWeftstalkerArdentRealPhotoOcrTypoAndCollectorFooter() {
        val result = CardScannerParser.extractCandidates(
            topLines = listOf("Wefrstalker Ardent 2R"),
            bottomLines = listOf("U 0169", "EOE • EN", "TM & © 2025 Wizards of the Coast"),
        )
        assertEquals("Wefrstalker Ardent", result.titleCandidates.first())
        assertEquals("EOE", result.setCodeHint)
        assertEquals("169", result.collectorNumberHint)

        val sim = CardScannerParser.similarityScore("Wefrstalker Ardent", "Weftstalker Ardent")
        assertTrue(sim >= 0.90, "Expected typo similarity >= 0.90, got $sim")
    }

    @Test
    fun extractsSetAndCollectorFromItalianRosieCottonCard() {
        val result = CardScannerParser.extractCandidates(
            topLines = listOf("Rosie Cotton di Via Sud 2W"),
            bottomLines = listOf("1/1", "U 0027", "LTR * IT  CLAUDIU-ANTONIU MAGHERUSAN", "TM & © 2023 Wizards of the Coast"),
        )
        assertEquals("Rosie Cotton di Via Sud", result.titleCandidates.first())
        assertTrue("LTR" in result.allSetCodeCandidates, "Expected LTR in ${result.allSetCodeCandidates}")
        assertTrue("27" in result.allCollectorNumberCandidates, "Expected 27 in ${result.allCollectorNumberCandidates}")

        val mergedOcr = CardScannerParser.extractCandidates(
            topLines = listOf("Rosie Cotton di Via Sud"),
            bottomLines = listOf("U0O27", "LTR o IT"),
        )
        assertTrue("LTR" in mergedOcr.allSetCodeCandidates)
        assertTrue("27" in mergedOcr.allCollectorNumberCandidates)
    }
}
