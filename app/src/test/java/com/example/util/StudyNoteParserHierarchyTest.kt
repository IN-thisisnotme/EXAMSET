package com.example.util

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDecoration
import com.example.model.KnowledgeFormatRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyNoteParserHierarchyTest {

    @Test
    fun `extractColonHeadingOrLead detects Tier-1 standalone subheadings and structural leads`() {
        val standalone = StudyNoteParser.extractColonHeadingOrLead("National Level:")
        assertNotNull(standalone)
        assertTrue(standalone!!.isStandaloneHeading)
        assertEquals("National Level", standalone.label)
        assertEquals("", standalone.body)

        val inlineStructural = StudyNoteParser.extractColonHeadingOrLead(
            "Way Forward: Focus on community-based preparedness."
        )
        assertNotNull(inlineStructural)
        assertFalse(inlineStructural!!.isStandaloneHeading)
        assertEquals("Way Forward", inlineStructural.label)
        assertEquals("Focus on community-based preparedness.", inlineStructural.body)

        val slashStructural = StudyNoteParser.extractColonHeadingOrLead(
            "Conclusion / Way Forward: Document and validate indigenous knowledge."
        )
        assertNotNull(slashStructural)
        assertFalse(slashStructural!!.isStandaloneHeading)
        assertEquals("Conclusion / Way Forward", slashStructural.label)
        assertEquals("Document and validate indigenous knowledge.", slashStructural.body)

        val bulletLead = StudyNoteParser.extractColonHeadingOrLead(
            "National Disaster Management Authority (NDMA): Chaired by the Prime Minister.",
            requireKnownForInlineBody = false
        )
        assertNotNull(bulletLead)
        assertFalse(bulletLead!!.isStandaloneHeading)
        assertEquals("National Disaster Management Authority (NDMA)", bulletLead.label)
        assertEquals("Chaired by the Prime Minister.", bulletLead.body)
    }

    @Test
    fun `extractColonHeadingOrLead rejects URLs, times, ratios, equations, and long prose sentences`() {
        assertNull(StudyNoteParser.extractColonHeadingOrLead("https://ndma.gov.in/guidelines"))
        assertNull(StudyNoteParser.extractColonHeadingOrLead("10:30 AM briefing at the ministry"))
        assertNull(StudyNoteParser.extractColonHeadingOrLead("Maintain ratio 3:2 in this step"))
        assertNull(StudyNoteParser.extractColonHeadingOrLead("F = m * a: Newton second law"))
        assertNull(
            StudyNoteParser.extractColonHeadingOrLead(
                "This sentence is far too long before the colon punctuation mark to qualify as a compact heading: ignored body"
            )
        )
    }

    @Test
    fun `long-form Q&A emits richSections with Subheading, Bullet, Callout without blockquote, and preserves keyTakeaway`() {
        val raw = """
            Q1. Discuss the Disaster Management Act 2005 institutional structure.
            Introduction: The Act shifted India from relief-centric to proactive disaster management.
            National Level:
            • National Disaster Management Authority (NDMA): Apex body chaired by the Prime Minister.
            • National Executive Committee (NEC): Coordinates execution across union ministries.
            Exam Tip: Remember Section 3 establishes NDMA while Section 14 establishes SDMA.
            Exam Trap: State Chief Minister chairs SDMA, not the Governor.
            Key Takeaway: Three-tier institutional synergy across Centre, State, and District.
        """.trimIndent()

        val blocks = StudyNoteParser.parseBlocks(raw, KnowledgeFormatRule())
        val card = blocks.filterIsInstance<StudyNoteBlock.MultiLinerCard>().firstOrNull()
        assertNotNull("Expected a MultiLinerCard for Q1", card)

        val sections = card!!.richSections
        assertTrue(
            "Expected Subheading section for National Level",
            sections.any { it is StudyNoteCardSection.Subheading && it.text == "National Level" }
        )
        assertTrue(
            "Expected Paragraph section for Introduction",
            sections.any { it is StudyNoteCardSection.Paragraph && it.text.startsWith("Introduction:") }
        )
        assertTrue(
            "Expected Bullet sections for NDMA & NEC",
            sections.count { it is StudyNoteCardSection.Bullet } >= 2
        )
        assertTrue(
            "Expected Callout for Exam Tip without >",
            sections.any { it is StudyNoteCardSection.Callout && it.label.equals("Exam Tip", ignoreCase = true) }
        )
        assertTrue(
            "Expected Callout for Exam Trap without >",
            sections.any { it is StudyNoteCardSection.Callout && it.label.equals("Exam Trap", ignoreCase = true) }
        )
        assertEquals(
            "Three-tier institutional synergy across Centre, State, and District.",
            card.keyTakeaway
        )
    }

    @Test
    fun `standalone callouts without blockquote emit top-level Callout blocks`() {
        val raw = """
            Exam Tip: Always check Constitutional Article numbers before eliminating options.
            Mnemonic: P-N-S stands for Primary, National, State tiers.
        """.trimIndent()

        val blocks = StudyNoteParser.parseBlocks(raw, KnowledgeFormatRule(includeCallouts = true))
        val callouts = blocks.filterIsInstance<StudyNoteBlock.Callout>()
        assertEquals(2, callouts.size)
        assertEquals("Exam Tip", callouts[0].label)
        assertEquals("Mnemonic", callouts[1].label)
    }

    @Test
    fun `RichTextHelper renders underline and backtick monospace spans properly`() {
        val annotated = RichTextHelper.buildRichText("<u>Important</u> and `code`")
        assertEquals("Important and code", annotated.text)

        val underlineSpan = annotated.spanStyles.firstOrNull {
            it.item.textDecoration == TextDecoration.Underline
        }
        assertNotNull("Expected underline SpanStyle for <u>Important</u>", underlineSpan)
        assertEquals("Important", annotated.text.substring(underlineSpan!!.start, underlineSpan.end))

        val monoSpan = annotated.spanStyles.firstOrNull {
            it.item.fontFamily == FontFamily.Monospace
        }
        assertNotNull("Expected Monospace SpanStyle for `code`", monoSpan)
        assertEquals("code", annotated.text.substring(monoSpan!!.start, monoSpan.end))
    }
}
