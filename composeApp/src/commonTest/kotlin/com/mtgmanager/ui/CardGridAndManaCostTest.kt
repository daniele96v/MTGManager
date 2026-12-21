package com.mtgmanager.ui

import androidx.compose.foundation.lazy.grid.GridCells
import com.mtgmanager.core.ui.adaptive.WindowWidthClass
import com.mtgmanager.core.ui.components.CardGridSize
import com.mtgmanager.core.ui.components.parseManaCostFaces
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CardGridAndManaCostTest {

    @Test
    fun compactAndroidGridUsesFixed4_2_1Columns() {
        assertEquals(GridCells.Fixed(4), CardGridSize.SMALL.toGridCells(WindowWidthClass.COMPACT))
        assertEquals(GridCells.Fixed(2), CardGridSize.MEDIUM.toGridCells(WindowWidthClass.COMPACT))
        assertEquals(GridCells.Fixed(1), CardGridSize.LARGE.toGridCells(WindowWidthClass.COMPACT))
    }

    @Test
    fun desktopGridUsesDistinctAdaptiveWidths() {
        assertTrue(CardGridSize.SMALL.toGridCells(WindowWidthClass.EXPANDED) is GridCells.Adaptive)
        assertTrue(CardGridSize.SMALL.minCellWidth < CardGridSize.MEDIUM.minCellWidth)
        assertTrue(CardGridSize.MEDIUM.minCellWidth < CardGridSize.LARGE.minCellWidth)
    }

    @Test
    fun compactTileIsEnabledOnlyForCompactSmall() {
        assertTrue(CardGridSize.SMALL.isCompactTile(WindowWidthClass.COMPACT))
        assertFalse(CardGridSize.MEDIUM.isCompactTile(WindowWidthClass.COMPACT))
        assertFalse(CardGridSize.LARGE.isCompactTile(WindowWidthClass.COMPACT))
        assertFalse(CardGridSize.SMALL.isCompactTile(WindowWidthClass.MEDIUM))
        assertFalse(CardGridSize.SMALL.isCompactTile(WindowWidthClass.EXPANDED))
    }

    @Test
    fun parseManaCostFacesHandlesStandardAndSplitCards() {
        assertEquals(
            listOf(listOf("4", "U")),
            parseManaCostFaces("{4}{U}"),
        )
        assertEquals(
            listOf(listOf("1", "R"), listOf("1", "W")),
            parseManaCostFaces("{1}{R} // {1}{W}"),
        )
        assertEquals(
            emptyList(),
            parseManaCostFaces(""),
        )
    }
}
