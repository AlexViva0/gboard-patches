package dev.jason.gboardpatches.patches.gboard.features.coloros17

import app.morphe.patcher.patch.resourcePatch
import dev.jason.gboardpatches.patches.gboard.shared.ANDROID_NS
import dev.jason.gboardpatches.patches.gboard.shared.GBOARD_SETTINGS_XML_PATHS
import dev.jason.gboardpatches.patches.gboard.shared.childElements
import dev.jason.gboardpatches.patches.gboard.shared.elements
import dev.jason.gboardpatches.patches.shared.Constants.COMPATIBILITY_GBOARD
import org.w3c.dom.Document
import org.w3c.dom.Element

internal const val COLOROS17_SETTINGS_ACTIVITY_CLASS =
    "dev.coloros17.gboard.extension.settings.ColorOs17SettingsActivity"
private const val ENTRY_KEY = "coloros17_ui_settings_entry"
private const val ENTRY_TITLE = "ColorOS 17 UI"
private const val HEADER_PREFERENCE_TAG =
    "com.google.android.libraries.inputmethod.settings.widget.HeaderPreference"
private const val PREFERENCE_CATEGORY_TAG = "androidx.preference.PreferenceCategory"

internal val gboardColorOs17SettingsPatch = resourcePatch(
    description = "Adds the ColorOS 17 UI screen to Gboard settings.",
) {
    compatibleWith(COMPATIBILITY_GBOARD)
    finalize {
        document("AndroidManifest.xml").use { manifest ->
            registerColorOs17Activity(manifest)
            val packageName = manifest.documentElement.getAttribute("package")
            GBOARD_SETTINGS_XML_PATHS.forEach { path ->
                document(path).use { settings -> addColorOs17SettingsEntry(settings, packageName) }
            }
        }
    }
}

internal fun registerColorOs17Activity(manifest: Document) {
    val application = manifest.documentElement.childElements("application").firstOrNull()
        ?: error("Could not find application element in AndroidManifest.xml")
    val activity = application.childElements("activity").firstOrNull {
        it.getAttributeNS(ANDROID_NS, "name") == COLOROS17_SETTINGS_ACTIVITY_CLASS
    } ?: manifest.createElement("activity").also(application::appendChild)
    activity.setAndroid("name", COLOROS17_SETTINGS_ACTIVITY_CLASS)
    activity.setAndroid("label", ENTRY_TITLE)
    // Only opened from Gboard's own settings, so no other app needs access.
    activity.setAndroid("exported", "false")
    activity.setAndroid("theme", "@android:style/Theme.DeviceDefault.NoActionBar")
}

internal fun addColorOs17SettingsEntry(settings: Document, packageName: String) {
    val root = settings.documentElement
    if (settings.getElementsByTagName("*").elements()
            .any { it.getAttributeNS(ANDROID_NS, "key") == ENTRY_KEY }
    ) {
        return
    }
    val parent = root.childElements(PREFERENCE_CATEGORY_TAG).lastOrNull() ?: root
    val entry = settings.createElement(HEADER_PREFERENCE_TAG).also(parent::appendChild)
    entry.setAndroid("persistent", "false")
    entry.setAndroid("title", ENTRY_TITLE)
    entry.setAndroid("selectable", "true")
    entry.setAndroid("key", ENTRY_KEY)
    val intent = settings.createElement("intent").also(entry::appendChild)
    intent.setAndroid("action", "android.intent.action.MAIN")
    intent.setAndroid("targetPackage", packageName)
    intent.setAndroid("targetClass", COLOROS17_SETTINGS_ACTIVITY_CLASS)
}

/** Finalizers have no fixed order, so Package Rename calls this for an entry added before it. */
internal fun retargetColorOs17SettingsEntry(settings: Document, packageName: String) {
    settings.getElementsByTagName("intent").elements()
        .filter { it.getAttributeNS(ANDROID_NS, "targetClass") == COLOROS17_SETTINGS_ACTIVITY_CLASS }
        .forEach { it.setAndroid("targetPackage", packageName) }
}

private fun Element.setAndroid(name: String, value: String) =
    setAttributeNS(ANDROID_NS, "android:$name", value)
