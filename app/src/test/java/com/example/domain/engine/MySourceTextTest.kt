package com.example.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MySourceTextTest {
    private val german = "Die Regierung hat gestern beschlossen, dass die Städte mehr Geld für den Ausbau der Radwege bekommen. " +
        "Nach Ansicht der Fachleute ist das nicht genug, weil der Verkehr in den Städten sehr stark zunimmt und die Menschen " +
        "auch auf dem Land mit dem Rad zur Arbeit fahren wollen. Es wird noch lange darüber gesprochen werden, ob die Mittel reichen."
    private val english = "The government decided yesterday that the cities will receive more money for the expansion of cycle paths. " +
        "According to the experts this is not enough, because the traffic in the cities is growing very fast and the people " +
        "in the countryside also want to cycle to work. It will be discussed for a long time whether the funds are sufficient."

    @Test fun germanTextPasses() {
        val v = MySourceText.assess(german)
        assertTrue(v.toString(), v is MySourceText.Verdict.Ok)
        assertNull(MySourceText.rejectionMessageDe(v))
    }

    @Test fun englishTextIsRejectedAsNotGerman() {
        assertEquals(MySourceText.Verdict.NotGerman, MySourceText.assess(english))
        assertTrue(MySourceText.rejectionMessageDe(MySourceText.Verdict.NotGerman)!!.contains("nicht auf Deutsch"))
    }

    @Test fun shortTextIsReportedWithItsWordCountBeforeLanguageIsJudged() {
        val v = MySourceText.assess("Das ist ein kurzer Satz.")
        assertEquals(MySourceText.Verdict.TooShort(5), v)
        assertTrue(MySourceText.rejectionMessageDe(v)!!.contains("5 Wörter"))
        assertEquals(MySourceText.Verdict.TooShort(0), MySourceText.assess(""))
    }

    @Test fun runOfMeaninglessTokensIsNotGerman() {
        val junk = (1..80).joinToString(" ") { "foo" + "bar".repeat(it % 3 + 1) }
        assertEquals(MySourceText.Verdict.NotGerman, MySourceText.assess(junk))
    }

    @Test fun urlDetectionAndScreening() {
        assertTrue(MySourceText.looksLikeUrl("https://www.tagesschau.de/inland/x"))
        assertTrue(MySourceText.looksLikeUrl("  www.zeit.de/a  "))
        assertFalse(MySourceText.looksLikeUrl("Ein Satz mit https://x.de darin"))
        assertFalse(MySourceText.looksLikeUrl(""))
        val ok = MySourceText.checkUrl("https://www.tagesschau.de/inland/x") as MySourceText.UrlCheck.Ok
        assertEquals("tagesschau.de", ok.host)
        assertEquals("https://www.zeit.de/a", (MySourceText.checkUrl("www.zeit.de/a") as MySourceText.UrlCheck.Ok).url)
        listOf("http://x.de/a", "ftp://x.de", "https://localhost/x", "https://user:pw@x.de/a", "https://x.de:8443/a", "https://" + "a".repeat(2100) + ".de")
            .forEach { assertTrue(it.take(30), MySourceText.checkUrl(it) is MySourceText.UrlCheck.Bad) }
        assertTrue((MySourceText.checkUrl("http://x.de/a") as MySourceText.UrlCheck.Bad).messageDe.contains("https"))
    }

    @Test fun prepareNormalisesAndStripsInvisibleCharacters() {
        val c = MySourceText.prepare("  Erste​ Zeile  mit   Lücken\r\n\r\n\r\n\r\nZweiter Absatz\u0007\t \n")
        assertEquals("Erste Zeile mit Lücken\n\nZweiter Absatz", c.text)
        assertFalse(c.truncated)
    }

    @Test fun prepareCapsLongTextAtAParagraphAndSaysSo() {
        val para = "Satz eins ist hier. ".repeat(50).trim()
        val long = (1..200).joinToString("\n\n") { para }
        val c = MySourceText.prepare(long)
        assertTrue(c.truncated)
        assertTrue(c.text.length <= MySourceText.MAX_CHARS)
        assertTrue(c.text.endsWith("hier."))
    }

    @Test fun paragraphsSplitOnBlankLinesOrSingleLinesAndDropHeadingMarks() {
        assertEquals(listOf("Titel", "Eins", "Zwei"), MySourceText.paragraphs("## Titel\n\nEins\n\nZwei"))
        assertEquals(listOf("Eins", "Zwei"), MySourceText.paragraphs("Eins\nZwei"))
        assertEquals(emptyList<String>(), MySourceText.paragraphs("  \n\n "))
    }

    @Test fun titleIsFirstLineShortenedAtAWordBoundary() {
        assertEquals("Eingefügter Text", MySourceText.titleFrom(""))
        assertEquals("Kurz", MySourceText.titleFrom("\n\nKurz\nrest"))
        val t = MySourceText.titleFrom("Wort ".repeat(40))
        assertTrue(t.length <= MySourceText.MAX_TITLE_CHARS + 2)
        assertTrue(t.endsWith(" …"))
    }

    @Test fun wordCountCountsLettersAndHyphenatedWordsNotDigits() {
        assertEquals(5, MySourceText.wordCount("Süße Äpfel, E-Mail und 123 Öl!"))
    }
}
