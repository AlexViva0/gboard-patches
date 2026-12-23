package dev.jason.gboardpatches.patches.gboard.features.coloros17

import dev.jason.gboardpatches.patches.gboard.shared.ANDROID_NS
import dev.jason.gboardpatches.patches.gboard.shared.elements
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element

class GboardColorOs17SettingsPatchTest {
    @Test
    fun `settings screen is private and registered once`() {
        val manifest = parse("""<manifest package="a.b"><application/></manifest>""")
        repeat(2) { registerColorOs17Activity(manifest) }

        val activity = manifest.getElementsByTagName("activity").elements().single()
        assertEquals(COLOROS17_SETTINGS_ACTIVITY_CLASS, activity.android("name"))
        assertEquals("false", activity.android("exported"))
    }

    @Test
    fun `settings entry is added once and follows a package rename`() {
        val settings = parse(
            """<PreferenceScreen><androidx.preference.PreferenceCategory/></PreferenceScreen>""",
        )
        repeat(2) { addColorOs17SettingsEntry(settings, "a.b") }
        val intent = settings.getElementsByTagName("intent").elements().single()
        assertEquals("a.b", intent.android("targetPackage"))

        retargetColorOs17SettingsEntry(settings, "dev.jason.a.b")
        assertEquals("dev.jason.a.b", intent.android("targetPackage"))
    }

    private fun Element.android(name: String) = getAttributeNS(ANDROID_NS, name)

    private fun parse(xml: String): Document = DocumentBuilderFactory.newInstance()
        .apply { isNamespaceAware = true }
        .newDocumentBuilder()
        .parse(xml.byteInputStream())
}
