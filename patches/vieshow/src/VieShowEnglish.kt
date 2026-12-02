package vieshow.english

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.SupportedAbi
import app.morphe.patcher.patch.booleanOption
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile
import app.morphe.patcher.patch.resourceXml
import app.morphe.patcher.patch.stringOption
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.security.MessageDigest

private const val LIBRARY_PATH = "lib/arm64-v8a/libapp.so"
private const val ENGLISH_LIBRARY_PATH = "lib/arm64-v8a/libapp_vieshow_english.so"
private const val LANGUAGE_EXTENSION = "Lvieshow/english/extension/LanguageSettings;"
private const val WEB_PAGE_FINISHED_HOOK =
    "invoke-static {p1, p2}, Lvieshow/english/extension/WebPageEnglish;->onPageFinished(Landroid/webkit/WebView;Ljava/lang/String;)V"
private const val WEB_PAGE_STARTED_HOOK =
    "invoke-static {p1, p2}, Lvieshow/english/extension/WebPageEnglish;->onPageStarted(Landroid/webkit/WebView;Ljava/lang/String;)V"
private const val FLUTTER_WEB_VIEW_CLIENT =
    "Lio/flutter/plugins/webviewflutter/WebViewClientProxyApi\$WebViewClientImpl;"

private const val STOCK_PACKAGE = "com.vieshow.vscinemas"
private const val CLONE_PACKAGE = "com.vieshow.vscinemas.english"
private val androidPackageName = Regex("[A-Za-z][A-Za-z0-9_]*(?:[.][A-Za-z][A-Za-z0-9_]*)+")
private val vieShowCompatibility = Compatibility(
    name = "Vie Show Cinemas",
    packageName = STOCK_PACKAGE,
    apkFileType = ApkFileType.XAPK_REQUIRED,
    targets = listOf(
        AppTarget(
            version = "1.0.5",
            versionCodes = mapOf(SupportedAbi.ARM64_V8A to 31),
            isExperimental = true,
            minSdk = 29,
        ),
    ),
)

@Suppress("unused")
val vieShowEnglish = patch(
    name = "English translation",
    description = "Translates the app and adds an in-app language switcher.",
    default = true,
) {
    extendWith("vieshow/english/language-settings.mpe")
    compatibleWith(vieShowCompatibility)

    val language by stringOption(
        key = "language",
        default = "en",
        values = linkedMapOf("English" to "en", "繁體中文 (Traditional Chinese)" to "zh-TW"),
        title = "Default app language",
        description = "Choose the language before you use the in-app picker for the first time.",
        required = true,
        validator = { it == "en" || it == "zh-TW" },
    )
    val englishMovieTitles by booleanOption(
        key = "englishMovieTitles",
        default = true,
        title = "English movie titles",
        description = "In English mode, prefer English movie titles and use known English titles in My tickets.",
    )

    execute {
        val library = resourceFile(LIBRARY_PATH)
        check(library.isFile) { "The input is missing the Vie Show ARM64 split." }

        val original = library.readBytes()
        val useTitles = englishMovieTitles == true
        val translated = Recipe.apply(original, if (useTitles) "combined" else "translation")
        val traditional = Recipe.apply(original, "traditional")

        installLanguageHooks()
        resourceXml("AndroidManifest.xml").use { manifest ->
            // The newly added library is compressed in the APK. Android must
            // extract it before Flutter can load it by name.
            val application = manifest.elements("application").single()
            application.setAttribute("android:extractNativeLibs", "true")
            application.appendChild("activity") {
                setAttribute("android:name", "vieshow.english.extension.LanguageReloadActivity")
                setAttribute("android:exported", "false")
                setAttribute("android:process", ":vieshow_language")
                setAttribute("android:launchMode", "singleTop")
                setAttribute("android:theme", "@android:style/Theme.Material.Light.NoActionBar")
            }
        }
        library.writeBytes(traditional)
        resourceFile(ENGLISH_LIBRARY_PATH, copy = false).writeBytes(translated)
        for (name in listOf(
            "vieshow_unrated.png", "vieshow_rating_g.png", "vieshow_rating_p.png",
            "vieshow_rating_pg12.png", "vieshow_rating_pg15.png", "vieshow_rating_r.png",
        )) {
            checkNotNull(Recipe::class.java.getResourceAsStream("/vieshow/english/$name")).use { badge ->
                resourceFile("assets/flutter_assets/assets/icons/$name", copy = false)
                    .writeBytes(badge.readBytes())
            }
        }
        resourceFile("assets/vieshow-language-default.txt", copy = false)
            .writeText(checkNotNull(language))
        for (name in listOf(
            "vieshow-web-english.js", "benefits-prices.tsv",
            "legal-guarantee.html", "legal-privacy.html",
        )) {
            checkNotNull(Recipe::class.java.getResourceAsStream("/vieshow/english/$name")).use { asset ->
                resourceFile("assets/$name", copy = false).writeBytes(asset.readBytes())
            }
        }
    }
}

@Suppress("unused")
val cloneVieShow = patch(
    name = "Clone app",
    description = "Installs the patched app alongside the original with separate app data.",
    default = false,
) {
    compatibleWith(vieShowCompatibility)

    val packageName by stringOption(
        key = "packageName",
        default = CLONE_PACKAGE,
        title = "Clone package name",
        description = "Android package identifier for the separate install. Keep it the same when updating the clone.",
        required = true,
        validator = { it != null && it != STOCK_PACKAGE && androidPackageName.matches(it) },
    )

    execute {
        val clone = checkNotNull(packageName)
        resourceXml("AndroidManifest.xml").use { manifest ->
            check(manifest.root.attribute("package") == STOCK_PACKAGE) {
                "Another patch already changed the Vie Show package name."
            }
            manifest.root.setAttribute("package", clone)

            // Component classes still live under their original Java names.
            // Only identifiers owned by the Android package must be unique.
            for (tag in listOf("permission", "uses-permission")) {
                for (permission in manifest.elements(tag)) {
                    val name = permission.attribute("android:name") ?: continue
                    if (name.startsWith("$STOCK_PACKAGE.")) {
                        permission.setAttribute("android:name", clone + name.removePrefix(STOCK_PACKAGE))
                    }
                }
            }
            for (provider in manifest.elements("provider")) {
                val authorities = provider.attribute("android:authorities") ?: continue
                val renamed = authorities.split(';').joinToString(";") { authority ->
                    if (authority.startsWith("$STOCK_PACKAGE.")) {
                        clone + authority.removePrefix(STOCK_PACKAGE)
                    } else {
                        authority
                    }
                }
                if (renamed != authorities) provider.setAttribute("android:authorities", renamed)
            }
        }
    }
}

@Suppress("unused")
val vieShowAppName = patch(
    name = "English app name",
    description = "Sets the name shown in the Android launcher and app settings.",
    default = false,
) {
    compatibleWith(vieShowCompatibility)

    val appName by stringOption(
        key = "appName",
        default = "Vie Show English",
        title = "Launcher name",
        description = "Choose the name shown below the app icon.",
        required = true,
        validator = {
            !it.isNullOrBlank() && it.none(Char::isISOControl) &&
                it.trim().first() !in listOf('@', '?')
        },
    )

    execute {
        val name = checkNotNull(appName).trim()
        resourceXml("AndroidManifest.xml").use { manifest ->
            val application = manifest.elements("application").single()
            application.setAttribute("android:label", name)
        }
    }
}

private fun installLanguageHooks() {
    val load = mutableClassDefBy("Lio/flutter/embedding/engine/loader/ApplicationInfoLoader;")
        .methods.single { it.name == "load" }
    val loaderInstructions = checkNotNull(load.implementation).instructions
    check(loaderInstructions[9].opcode == Opcode.MOVE_RESULT_OBJECT &&
        (loaderInstructions[8] as? ReferenceInstruction)?.reference.toString().contains("->getStringWithFallback(")) {
        "Vie Show's Flutter library loader does not match build 31."
    }
    load.addInstructions(10, """
        invoke-static {p0, v2}, $LANGUAGE_EXTENSION->selectAotLibrary(Landroid/content/Context;Ljava/lang/String;)Ljava/lang/String;
        move-result-object v2
    """.trimIndent())

    val activity = mutableClassDefBy("Lio/flutter/embedding/android/FlutterFragmentActivity;")
        .methods.single { it.name == "onCreate" }
    val activityInstructions = checkNotNull(activity.implementation).instructions
    check((activityInstructions[8] as? ReferenceInstruction)?.reference.toString().contains("->setContentView(")) {
        "Vie Show's Flutter activity does not match build 31."
    }
    activity.addInstructions(9, "invoke-static {p0}, $LANGUAGE_EXTENSION->attach(Landroid/app/Activity;)V")

    val platform = mutableClassDefBy("Lio/flutter/embedding/engine/systemchannels/PlatformChannel\$1;")
        .methods.single { it.name == "onMethodCall" }
    val platformCode = checkNotNull(platform.implementation)
    check(platformCode.registerCount == 8 && platformCode.instructions.first().opcode == Opcode.CONST_STRING) {
        "Vie Show's Flutter platform handler does not match build 31."
    }
    platform.addInstructions(0, """
        iget-object v0, p1, Lio/flutter/plugin/common/MethodCall;->method:Ljava/lang/String;
        invoke-static {v0}, $LANGUAGE_EXTENSION->onPlatformMethod(Ljava/lang/String;)Z
        move-result v0
        if-eqz v0, :stock_platform_method
        const/4 v0, 0x0
        invoke-interface {p2, v0}, Lio/flutter/plugin/common/MethodChannel${'$'}Result;->success(Ljava/lang/Object;)V
        return-void
        :stock_platform_method
        nop
    """.trimIndent())

    val back = mutableClassDefBy("Lio/flutter/embedding/android/FlutterFragment;")
        .methods.single { it.name == "onBackPressed" }
    val backCode = checkNotNull(back.implementation)
    check(backCode.registerCount == 2 && backCode.instructions.first().opcode == Opcode.CONST_STRING) {
        "Vie Show's Flutter back handler does not match build 31."
    }
    back.addInstructions(0, """
        invoke-static {}, $LANGUAGE_EXTENSION->closePage()Z
        move-result v0
        if-eqz v0, :stock_back
        return-void
        :stock_back
        nop
    """.trimIndent())

    val pageFinished = webViewCallback(FLUTTER_WEB_VIEW_CLIENT, "onPageFinished")
    val webInstructions = checkNotNull(pageFinished.implementation).instructions
    check(webInstructions.size == 7 && webInstructions.last().opcode == Opcode.RETURN_VOID &&
        (webInstructions[5] as? ReferenceInstruction)?.reference.toString().contains("->runOnMainThread(")) {
        "Vie Show's WebView callback does not match build 31."
    }
    pageFinished.addInstructions(6, WEB_PAGE_FINISHED_HOOK)
    webViewCallback(FLUTTER_WEB_VIEW_CLIENT, "onPageStarted").addInstructions(0, WEB_PAGE_STARTED_HOOK)

    val loadUrl = mutableClassDefBy("Lio/flutter/plugins/webviewflutter/WebViewProxyApi;")
        .methods.single {
            it.name == "loadUrl" && it.parameterTypes.map(CharSequence::toString) ==
                listOf("Landroid/webkit/WebView;", "Ljava/lang/String;", "Ljava/util/Map;")
        }
    val loadInstructions = checkNotNull(loadUrl.implementation).instructions
    check((loadInstructions.first() as? ReferenceInstruction)?.reference.toString()
        .contains("Landroid/webkit/WebView;->loadUrl(")) {
        "Vie Show's WebView load method does not match build 31."
    }
    loadUrl.addInstructions(0,
        "invoke-static {p1, p2}, Lvieshow/english/extension/WebPageEnglish;->onLoadRequested(Landroid/webkit/WebView;Ljava/lang/String;)V")

    // Keep the hooks for screens that use flutter_inappwebview.
    for (name in listOf("InAppWebViewClient", "InAppWebViewClientCompat")) {
        val type = "Lcom/pichillilorenzo/flutter_inappwebview_android/webview/in_app_webview/$name;"
        val client = webViewCallback(type, "onPageFinished")
        val instructions = checkNotNull(client.implementation).instructions
        check(instructions.size == 21 && instructions.last().opcode == Opcode.RETURN_VOID &&
            (instructions[19] as? ReferenceInstruction)?.reference.toString().contains("->onLoadStop(")) {
            "Vie Show's $name callback does not match build 31."
        }
        // Use the original callback arguments before the client reuses its parameter registers.
        client.addInstructions(0, WEB_PAGE_FINISHED_HOOK)
        webViewCallback(type, "onPageStarted").addInstructions(0, WEB_PAGE_STARTED_HOOK)
    }
}

private fun webViewCallback(clientType: String, callback: String) = mutableClassDefBy(clientType).methods.single {
    val parameters = it.parameterTypes.map(CharSequence::toString)
    val page = listOf("Landroid/webkit/WebView;", "Ljava/lang/String;")
    it.name == callback && parameters ==
        if (callback == "onPageStarted") page + "Landroid/graphics/Bitmap;" else page
}

private object Recipe {
    fun apply(original: ByteArray, name: String): ByteArray {
        val recipe = checkNotNull(Recipe::class.java.getResourceAsStream("/vieshow/english/$name.recipe")) {
            "The English patch bundle is missing its translation data."
        }
        return DataInputStream(recipe).use { apply(original, it) }
    }

    private fun apply(original: ByteArray, input: DataInputStream): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        val expectedOriginal = readHash(input)
        val expectedTranslation = readHash(input)
        check(digest.digest(original).contentEquals(expectedOriginal)) {
            "Unsupported Vie Show library. This patch requires version 1.0.5 (build 31) for ARM64."
        }

        val editCount = input.readInt()
        check(editCount in 0..10_000) { "Invalid number of translation records." }
        val output = ByteArrayOutputStream(original.size)
        var previousEnd = 0
        repeat(editCount) {
            val start = input.readInt()
            val end = input.readInt()
            val replacementSize = input.readInt()
            check(start in previousEnd..original.size && end in start..original.size) {
                "Invalid translation record range."
            }
            check(replacementSize in 0..original.size) { "Invalid translation record length." }
            val replacement = ByteArray(replacementSize)
            input.readFully(replacement)
            output.write(original, previousEnd, start - previousEnd)
            output.write(replacement)
            previousEnd = end
        }
        check(input.read() == -1) { "Unexpected trailing translation data." }
        output.write(original, previousEnd, original.size - previousEnd)

        val patched = output.toByteArray()
        check(patched.size == original.size && digest.digest(patched).contentEquals(expectedTranslation)) {
            "The translated library failed its integrity check."
        }
        return patched
    }

    private fun readHash(input: DataInputStream) = ByteArray(32).also { input.readFully(it) }
}
