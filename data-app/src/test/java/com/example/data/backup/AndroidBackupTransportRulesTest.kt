package com.example.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

/** Source-level Android transport contract, not a claim that a transport performed a restore. */
class AndroidBackupTransportRulesTest {
    private val android = "http://schemas.android.com/apk/res/android"
    private val snapshot = "${AutoBackup.DIR}/${AutoBackup.FILE_NAME}"

    private fun read(path: String): Element {
        val file = listOf(File(path), File("..", path)).firstOrNull(File::isFile)
        assertNotNull("Cannot verify the actual repository source: $path", file)
        return DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            setAttribute("http://javax.xml.XMLConstants/property/accessExternalDTD", "")
            setAttribute("http://javax.xml.XMLConstants/property/accessExternalSchema", "")
        }.newDocumentBuilder().parse(requireNotNull(file)).documentElement
    }

    private fun children(node: Element): List<Element> =
        (0 until node.childNodes.length).mapNotNull { node.childNodes.item(it) as? Element }

    private fun assertSnapshotOnly(root: Element) {
        val rules = children(root)
        assertEquals("${root.tagName} permits one exact file and no database, prefs or broad directory", 1, rules.size)
        val rule = rules.single()
        assertEquals("include", rule.tagName)
        assertEquals("file", rule.getAttribute("domain"))
        assertEquals(snapshot, rule.getAttribute("path"))
        assertEquals("No alternate transport attributes", 2, rule.attributes.length)
        assertEquals(0, children(rule).size)
    }

    @Test fun bothAndroidRuleVersionsAreActuallyWiredToTheApplication() {
        val root = read("app/src/main/AndroidManifest.xml")
        val app = children(root).single { it.tagName == "application" }
        assertEquals("true", app.getAttributeNS(android, "allowBackup"))
        assertEquals("@xml/backup_rules", app.getAttributeNS(android, "fullBackupContent"))
        assertEquals("@xml/data_extraction_rules", app.getAttributeNS(android, "dataExtractionRules"))
    }

    @Test fun legacyAndroidAutoBackupOnlyAllowsTheExactWriterPath() {
        val rules = read("app/src/main/res/xml/backup_rules.xml")
        assertEquals("full-backup-content", rules.tagName)
        assertSnapshotOnly(rules)
    }

    @Test fun modernCloudAndDeviceTransferEachOnlyAllowTheExactWriterPath() {
        val rules = read("app/src/main/res/xml/data_extraction_rules.xml")
        assertEquals("data-extraction-rules", rules.tagName)
        val transports = children(rules)
        assertEquals(listOf("cloud-backup", "device-transfer"), transports.map { it.tagName })
        transports.forEach(::assertSnapshotOnly)
    }
}
