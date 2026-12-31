package app.badcat.client

import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class ReaderCssDocumentTest {
    @Test
    fun processedBookContentDoesNotReceiveASecondCssParagraphIndent() {
        val document = projectFile("src/main/java/app/badcat/client/ReaderCssDocument.kt").readText()
        val activity = projectFile("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        assertTrue(activity.contains("val indent = if (currentChapterParagraphIndentApplied) \"\" else ReadBookConfig.paragraphIndent"))
        assertTrue(activity.contains("paragraphIndentText = indent"))
        assertTrue(activity.contains("currentChapterParagraphIndentApplied = result.value.bookContent != null"))
    }

    private fun projectFile(path: String): File {
        return listOf(File("app/$path"), File(path)).firstOrNull { it.isFile }
            ?: error("Missing project file: $path")
    }

    @Test
    fun nativeCssProjectionRemovesWebViewRootScopeForPerBlockHtml() {
        val css = ReaderCssDocument.renderNativeRules(listOf(
            ".reader-root .reader-paragraph" to "color: #123456; font-weight: bold;",
            ".reader-root .reader-paragraph:nth-child(2)" to "text-align: center;",
        ))
        assertTrue(css!!.contains(".reader-paragraph{color:#123456;font-weight:bold}"))
        assertTrue(css.contains(".reader-paragraph:nth-child(2){text-align:center}"))
        assertFalse(css.contains(".reader-root"))
    }

    @Test
    fun nativeCssProjectionRemovesReaderDocumentWrappersAndRejectsNonBodyRegions() {
        val css = ReaderCssDocument.renderNativeRules(
            listOf(".reader-content p" to "color: #123456;"),
        )
        assertTrue(css!!.contains("p{color:#123456}"))
        val directChild = ReaderCssDocument.renderNativeRules(
            listOf(".reader-content > p" to "color: #654321;"),
        )
        assertTrue(directChild!!.contains("p{color:#654321}"))
        assertTrue(ReaderCssDocument.renderNativeRules(
            listOf(".reader-header .reader-chapter-title" to "color: #123456;")
        ) == null)
        assertTrue(ReaderCssDocument.renderNativeRules(
            listOf(".reader-content" to "color: #123456;")
        ) == null)
    }

    @Test
    fun nativeCssProjectionPreservesSupportedSmallCapsProfileProperty() {
        val css = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "font-variant-caps: small-caps;"),
        )
        assertTrue(css!!.contains("font-variant-caps:small-caps"))
    }

    @Test
    fun nativeCssProjectionAcceptsBoundedObliqueFontStyleAngles() {
        listOf("normal", "italic", "oblique", "oblique 10deg", "oblique -30deg", "oblique 30deg")
            .forEach { value ->
                assertTrue(value, ReaderCssDocument.renderNativeRules(
                    listOf(".reader-paragraph" to "font-style:$value;"),
                ) != null)
            }
        listOf("oblique 31deg", "oblique 10deg 20deg", "oblique 10rad")
            .forEach { value ->
                assertTrue(value, ReaderCssDocument.renderNativeRules(
                    listOf(".reader-paragraph" to "font-style:$value;"),
                ) == null)
            }
    }

    @Test
    fun nativeCssProjectionAcceptsSupportedFontVariantCapsModesAndRejectsConflicts() {
        listOf(
            "normal", "small-caps", "all-small-caps", "petite-caps",
            "all-petite-caps", "unicase", "titling-caps",
        ).forEach { value ->
            assertTrue(value, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "font-variant-caps:$value;"),
            ) != null)
        }
        assertTrue(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "font-variant-caps:small-caps bold;"),
        ) == null)
        assertTrue(ReaderCssDocument.renderNativeRules(
            listOf(
                ".reader-paragraph" to "font-variant-caps:all-small-caps;",
                ".reader-paragraph strong" to "font-feature-settings:'liga' 1;",
            ),
        ) == null)
    }

    @Test
    fun nativeCssProjectionAcceptsFontFeatureSettingsForTheNativeTypefaceBridge() {
        val css = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "font-feature-settings: 'liga' 0, 'kern' 1;"),
        )
        assertTrue(css!!.contains("font-feature-settings:'liga' 0, 'kern' 1"))
    }

    @Test
    fun nativeCssProjectionAcceptsWordSpacingForTheNativeHtmlPaintBridge() {
        val css = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "word-spacing: 2px;"),
        )
        assertTrue(css!!.contains(".reader-paragraph{word-spacing:2px}"))
    }

    @Test
    fun nativeCssProjectionAcceptsJustifiedTextAndRejectsUnknownAlignmentValues() {
        val css = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-align: justify;"),
        )
        assertTrue(css!!.contains("text-align:justify"))
        assertTrue(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-align: match-parent;"),
        ) == null)
    }

    @Test
    fun nativeCssProjectionAcceptsBoundedTextUnderlineOffsetValues() {
        listOf("auto", "0", "2px", "-1.5pt", "0.25em", "10%").forEach { value ->
            assertTrue(value, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "text-underline-offset:$value;"),
            ) != null)
        }
        listOf("from-font", "1", "calc(2px)", "4097px", "17em", "1601%").forEach { value ->
            assertTrue(value, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "text-underline-offset:$value;"),
            ) == null)
        }
    }

    @Test
    fun nativeCssProjectionAcceptsTextDecorationLineLonghandAndRejectsUnsupportedTokens() {
        listOf("none", "underline", "overline line-through underline").forEach { value ->
            val css = ReaderCssDocument.renderNativeRules(listOf(".reader-paragraph" to "text-decoration-line: $value;"))
            assertTrue(value, css?.contains("text-decoration-line:$value") == true)
        }
        listOf("none underline", "underline underline", "blink", "spelling-error").forEach { value ->
            assertTrue(value, ReaderCssDocument.renderNativeRules(listOf(".reader-paragraph" to "text-decoration-line: $value;")) == null)
        }
    }

    @Test
    fun nativeCssProjectionAcceptsTextDecorationNoneAndRejectsUnsupportedLines() {
        val none = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-decoration: none;"),
        )
        assertTrue(none!!.contains("text-decoration:none"))
        assertTrue(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-decoration: underline line-through;"),
        ) != null)
        val overline = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-decoration: overline;"),
        )
        assertTrue(overline!!.contains(".reader-paragraph{text-decoration:overline}"))
        assertTrue(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-decoration: none underline;"),
        ) == null)
    }

    @Test
    fun nativeCssProjectionAcceptsDecorationColorForCanvasAndCurrentColor() {
        val explicit = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-decoration: underline; text-decoration-color: #123456;"),
        )
        assertTrue(explicit!!.contains("text-decoration-color:#123456"))
        val current = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-decoration: overline; text-decoration-color: currentColor;"),
        )
        assertTrue(current!!.contains("text-decoration-color:currentColor"))
    }

    @Test
    fun nativeCssProjectionAcceptsOnlyCanvasDecorationStyles() {
        val solid = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-decoration: underline; text-decoration-style: solid;"),
        )
        assertTrue(solid!!.contains("text-decoration-style:solid"))
        val dotted = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-decoration: underline; text-decoration-style: dotted;"),
        )
        assertTrue(dotted!!.contains("text-decoration-style:dotted"))
        val dashed = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-decoration: overline; text-decoration-style: dashed;"),
        )
        assertTrue(dashed!!.contains("text-decoration-style:dashed"))
        val wavy = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-decoration: underline; text-decoration-style: wavy;"),
        )
        assertTrue(wavy!!.contains("text-decoration-style:wavy"))
        assertTrue(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-decoration: underline; text-decoration-style: blink;"),
        ) == null)
        assertTrue(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-decoration-style: dotted;"),
        ) == null)
    }

    @Test
    fun nativeCssProjectionAcceptsBoundedMultipleTextShadowsAndRejectsUnsupportedForms() {
        listOf(
            "1px 2px",
            "-1.5pt 2px 3px currentColor",
            "1px 2px 3px rgba(1, 2, 3, .5)",
            "0.5em 1px 0.1em currentColor",
            "none",
            "1px 2px red, 3px 4px blue",
            "1px 2px rgba(1, 2, 3, .5), -2pt 0 1em currentColor",
        ).forEach { value ->
            assertTrue(value, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "text-shadow:$value;"),
            ) != null)
        }
        listOf(
            "1px 2px red, 3px 4px -1px blue",
            "1px 2px red, 3px 4px blue, 5px 6px green, 7px 8px black, 9px 10px white",
            "1 2px",
            "1px 2px -1px",
            "1px 2px 5000px",
            "1px 2px var(--shadow)",
            "1rem 1px",
        ).forEach { value ->
            assertTrue(value, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "text-shadow:$value;"),
            ) == null)
        }
    }

    @Test
    fun nativeCssProjectionAcceptsBoundedCanvasDecorationThicknessValues() {
        listOf("2px", "1.5pt", "25%", "0.5em", "auto", "0").forEach { value ->
            assertTrue(value, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "text-decoration:underline; text-decoration-thickness:$value;"),
            ) != null)
        }
        listOf("-1px", "calc(1px + 1px)", "1rem", "var(--thickness)", "from-font").forEach { value ->
            assertTrue(value, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "text-decoration:underline; text-decoration-thickness:$value;"),
            ) == null)
        }
        assertTrue(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-decoration-thickness:2px;"),
        ) == null)
    }

    @Test
    fun nativeCssProjectionSupportsAbsoluteFontRelativeAndContainerRelativeTextIndent() {
        val css = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-indent: 12px;"),
        )
        assertTrue(css!!.contains(".reader-paragraph{text-indent:12px}"))
        val relative = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-indent: 2em;")
        )
        assertTrue(relative!!.contains(".reader-paragraph{text-indent:2em}"))
        val percent = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-indent: 10%;")
        )
        assertTrue(percent!!.contains(".reader-paragraph{text-indent:10%}"))
    }

    @Test
    fun nativeCssProjectionAcceptsOnlyCanvasWhitespaceModes() {
        listOf("normal", "pre", "pre-wrap", "pre-line", "nowrap", "break-spaces").forEach { value ->
            val projected = ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "white-space: $value;"),
            )
            assertTrue(value, projected?.contains("white-space:$value") == true)
        }
        listOf("inherit")
            .forEach { value ->
                assertTrue(value, ReaderCssDocument.renderNativeRules(
                    listOf(".reader-paragraph" to "white-space:$value;"),
                ) == null)
            }
    }

    @Test
    fun nativeCssProjectionAcceptsBoundedIntegerTabSizeOnly() {
        listOf(1, 4, 8, 32).forEach { value ->
            val projected = ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "white-space:pre-wrap; tab-size:$value;"),
            )
            assertTrue(value.toString(), projected?.contains("tab-size:$value") == true)
        }
        listOf("0", "33", "4px", "auto", "inherit").forEach { value ->
            assertTrue(value, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "tab-size:$value;"),
            ) == null)
        }
    }

    @Test
    fun nativeCssProjectionAcceptsOnlyNormalWordBreakAndOverflowWrapForCanvas() {
        listOf("word-break:normal;", "overflow-wrap:normal;", "word-break:normal; overflow-wrap:normal;")
            .forEach { declaration -> assertTrue(declaration, ReaderCssDocument.renderNativeRules(listOf(".reader-paragraph" to declaration)) != null) }
        listOf("word-break:break-all;", "word-break:keep-all;", "overflow-wrap:anywhere;", "overflow-wrap:break-word;")
            .forEach { declaration -> assertTrue(declaration, ReaderCssDocument.renderNativeRules(listOf(".reader-paragraph" to declaration)) == null) }
    }

    @Test
    fun nativeCssProjectionSupportsHangingTextIndentAndRejectsUnmodeledFlags() {
        listOf("2em hanging", "hanging 2em", "12px hanging", "10% hanging", "0 hanging")
            .forEach { value ->
                assertTrue(value, ReaderCssDocument.renderNativeRules(
                    listOf(".reader-paragraph" to "text-indent:$value;"),
                ) != null)
            }
        listOf("hanging", "2em each-line", "2em hanging each-line", "2em hanging hanging", "17em hanging")
            .forEach { value ->
                assertTrue(value, ReaderCssDocument.renderNativeRules(
                    listOf(".reader-paragraph" to "text-indent:$value;"),
                ) == null)
            }
    }

    @Test
    fun nativeCssProjectionSupportsBoundedBlockInsetsAndRejectsUnmodeledBoxAxes() {
        val css = ReaderCssDocument.renderNativeRules(listOf(
            ".reader-paragraph" to "margin-left: 12px; padding-left: 4px; margin-top: 6px; padding-bottom: 8px;",
        ))
        assertTrue(css!!.contains("margin-left:12px"))
        assertTrue(css.contains("padding-left:4px"))
        assertTrue(css.contains("margin-top:6px"))
        assertTrue(css.contains("padding-bottom:8px"))
        val trailing = ReaderCssDocument.renderNativeRules(listOf(
            ".reader-paragraph" to "margin-right: 12px; padding-right: 8pt;",
        ))
        assertTrue(trailing!!.contains("margin-right:12px"))
        assertTrue(trailing.contains("padding-right:8pt"))
        assertTrue(ReaderCssDocument.renderNativeRules(listOf(".reader-paragraph" to "padding-right: 8%;")) == null)
        assertTrue(ReaderCssDocument.renderNativeRules(listOf(".reader-paragraph" to "margin: 8px;")) != null)
        assertTrue(ReaderCssDocument.renderNativeRules(listOf(".reader-paragraph" to "margin: 4096px;")) != null)
        assertTrue(ReaderCssDocument.renderNativeRules(listOf(".reader-paragraph" to "padding: 8px;")) != null)
        assertTrue(ReaderCssDocument.renderNativeRules(listOf(".reader-paragraph" to "margin: 1px 2px 3pt 4pt;")) != null)
        assertTrue(ReaderCssDocument.renderNativeRules(listOf(".reader-paragraph" to "padding: 1px 2%;")) == null)
        assertTrue(ReaderCssDocument.renderNativeRules(listOf(".reader-paragraph" to "margin: 4097px;")) == null)
        assertTrue(ReaderCssDocument.renderNativeRules(listOf(".reader-paragraph" to "padding: 4097pt;")) == null)
        assertTrue(ReaderCssDocument.renderNativeRules(listOf(".reader-paragraph" to "margin-left: 1em;")) == null)
    }

    @Test
    fun rendersStylesForExpandedReaderRegions() {
        val css = ReaderCssDocument.renderRules(
            listOf(
                ".reader-header" to "padding: 8px;",
                ".reader-book-title" to "font-size: 14px; color: #123456;",
                ".reader-chapter-title" to "line-height: 1.4; text-align: center;",
                ".reader-footer" to "opacity: 0.5;",
            ),
        )

        assertTrue(css.contains(".reader-root .reader-header{padding:8px}"))
        assertTrue(css.contains(".reader-root .reader-book-title{font-size:14px;color:#123456}"))
        assertTrue(css.contains(".reader-root .reader-chapter-title{line-height:1.4;text-align:center}"))
        assertTrue(css.contains(".reader-root .reader-footer{opacity:0.5}"))
    }

    @Test
    fun supportsCommonLayoutAndPercentageDeclarationsForChildSelectors() {
        val css = ReaderCssDocument.renderRules(
            listOf(
                ".reader-root .reader-paragraph:nth-child(2)" to
                    "max-width: 92%; text-decoration: underline; word-spacing: 2px;",
                ".reader-content" to "display: block; visibility: visible;",
            ),
        )

        assertTrue(css.contains(".reader-root .reader-paragraph:nth-child(2){max-width:92%;text-decoration:underline;word-spacing:2px}"))
        assertTrue(css.contains(".reader-root .reader-content{display:block;visibility:visible}"))
    }

    @Test
    fun supportsFlexLayoutAndOverflowDeclarationsForReaderChildren() {
        val css = ReaderCssDocument.renderRules(
            listOf(
                ".reader-content" to
                    "display: flex; flex-direction: column; gap: 8px; overflow-y: auto; box-sizing: border-box;",
                ".reader-paragraph" to "text-overflow: ellipsis; hyphens: auto; text-shadow: 1px 1px 2px #000000;",
            ),
        )

        assertTrue(css.contains(".reader-root .reader-content{display:flex;flex-direction:column;gap:8px;overflow-y:auto;box-sizing:border-box}"))
        assertTrue(css.contains(".reader-root .reader-paragraph{text-overflow:ellipsis;hyphens:auto;text-shadow:1px 1px 2px #000000}"))
    }

    @Test
    fun declarationSanitizerPreservesOnlyTerminalImportantPriorityMarkers() {
        val sanitized = ReaderCssDocument.sanitizeDeclarations(
            "color: #123456 ! important; font-style: oblique 12deg !IMPORTANT; " +
                "background-color: #ffffff important; color: expression(alert(1)) !important;",
        )

        assertTrue(sanitized.contains("color:#123456 !important"))
        assertTrue(sanitized.contains("font-style:oblique 12deg !important"))
        assertFalse(sanitized.contains("background-color"))
        assertFalse(sanitized.contains("expression"))
    }

    @Test
    fun nativeCssProjectionValidatesValuesWithoutPriorityAndRetainsImportantMarker() {
        val css = requireNotNull(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "color: #123456 ! important; font-style: oblique 12deg !IMPORTANT;"),
        ))
        assertTrue(css.contains("color:#123456 !important"))
        assertTrue(css.contains("font-style:oblique 12deg !important"))

        assertTrue(
            ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "font-style: oblique 90deg ! important;"),
            ) == null,
        )
    }

    @Test
    fun previewAndWebViewRuleProjectionRetainNormalizedImportantPriority() {
        val css = ReaderCssDocument.renderRules(
            listOf(".reader-paragraph" to "color: #123456 ! important;"),
        )
        assertTrue(css.contains("color:#123456 !important"))
    }

    @Test
    fun rejectsUnsafeDeclarationsAndKeepsValidRules() {
        val css = ReaderCssDocument.renderRules(
            listOf(
                ".reader-content" to "background-image: url(https://example.invalid/a);",
                ".reader-paragraph" to "font-size: 19px;",
            ),
        )

        assertFalse(css.contains("url("))
        assertTrue(css.contains(".reader-root .reader-paragraph{font-size:19px}"))
    }

    @Test
    fun rejectsScriptLikeValuesAndAtRulesWithoutDroppingSafeDeclarations() {
        val css = ReaderCssDocument.renderRules(
            listOf(
                ".reader-content" to "color: #123456; background-image: url(javascript:alert(1));",
                ".reader-paragraph" to "font-size: 18px; behavior: expression(alert(1));",
                "@import" to "color: #ffffff;",
            ),
        )
        assertTrue(css.contains(".reader-root .reader-content{color:#123456}"))
        assertTrue(css.contains(".reader-root .reader-paragraph{font-size:18px}"))
        assertFalse(css.contains("javascript", ignoreCase = true))
        assertFalse(css.contains("expression", ignoreCase = true))
        assertFalse(css.contains("@import", ignoreCase = true))
    }


    @Test
    fun rejectsMalformedAndUnscopableSelectorsWithoutAffectingValidRules() {
        val css = ReaderCssDocument.renderRules(
            listOf(
                "div:not(.ad, [data-x='y'])" to "color: #123456;",
                "div:not(.broken" to "color: #ffffff;",
                "body, html" to "font-size: 20px;",
                ".reader-paragraph" to "line-height: 1.8;",
            ),
        )
        assertTrue(css.contains(".reader-root div:not(.ad, [data-x='y']){color:#123456}"))
        assertTrue(css.contains(".reader-root body, .reader-root html{font-size:20px}"))
        assertTrue(css.contains(".reader-root .reader-paragraph{line-height:1.8}"))
        assertFalse(css.contains(".broken"))
    }


    @Test
    fun htmlParserNormalStringRegexesKeepKotlinEscapedWhitespacePatterns() {
        val parser = projectFile("src/main/java/app/badcat/client/runtime/LegadoPageHtmlSpannedParser.kt").readText()
        assertTrue(parser.contains("""Regex("(?is)</\\s*"""))
        assertTrue(parser.contains("""Regex(""" + "\"\"\"(?is)\\sstyle\\s*=\\s*" + "\"\"\""))
        assertTrue(parser.contains("""Regex(""" + "\"\"\"[\\t\\n\\u000C\\r ]+" + "\"\"\""))
    }


    @Test
    fun nativeCssProjectionAcceptsDoubleAndWavyDecorationStylesButRejectsUnknownValues() {
        val css = ReaderCssDocument.renderNativeRules(
            listOf(
                ".reader-paragraph" to "text-decoration: underline; text-decoration-style: double;",
                ".reader-paragraph:nth-child(2)" to "text-decoration: overline; text-decoration-style: wavy;",
            ),
        )
        assertTrue(css!!.contains("text-decoration-style:double"))
        assertTrue(css.contains("text-decoration-style:wavy"))
        assertTrue(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-decoration: underline wavy #123456 2px;"),
        ) != null)
        assertTrue(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-decoration: wavy;"),
        ) != null)
        assertTrue(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-decoration: red;"),
        ) != null)
        assertTrue(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-decoration: underline wavy blink 2px;"),
        ) == null)
        assertTrue(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-decoration: underline double dotted;"),
        ) == null)
        assertTrue(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-decoration: underline; text-decoration-style: blink;"),
        ) == null)
    }

    @Test
    fun nativeTextDecorationShorthandSupportsNoneWithStyleColorAndThicknessButRejectsInvalidColors() {
        assertTrue(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-decoration: none wavy #123456 2px;"),
        ) != null)
        assertTrue(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-decoration: none rgba(12, 34, 56, .5) 1pt;"),
        ) != null)
        listOf(
            "none underline",
            "none overline",
            "none none",
            "rgba(12, 34, 56, 1.5)",
            "rgba(12, 34, 56, 0..5)",
            "rgb(256, 34, 56)",
        ).forEach { value ->
            assertTrue(value, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "text-decoration: $value;"),
            ) == null)
        }
    }


    @Test
    fun nativeCssProjectionAcceptsOnlyTextTransformNone() {
        val css = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-transform: none;"),
        )
        assertTrue(css != null && css.contains("text-transform:none"))
        listOf("uppercase", "lowercase", "capitalize", "full-width", "full-size-kana", "inherit")
            .forEach { value ->
                assertTrue(value, ReaderCssDocument.renderNativeRules(
                    listOf(".reader-paragraph" to "text-transform:$value;"),
                ) == null)
            }
    }

    @Test
    fun nativeCssProjectionAcceptsOnlyLayoutNeutralDefaults() {
        val defaults = listOf(
            "visibility:visible", "opacity:1", "overflow:visible", "overflow-x:visible",
            "overflow-y:visible", "box-sizing:content-box", "text-overflow:clip",
            "border:none", "border-top:none", "border-right:none", "border-bottom:none",
            "border-left:none", "border-style:none", "outline:none", "outline-style:none",
        )
        defaults.forEach { declaration ->
            assertTrue(declaration, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "$declaration;"),
            ) != null)
        }
        val unsupported = listOf(
            "visibility:hidden", "opacity:0.5", "overflow:hidden", "overflow-x:auto",
            "overflow-y:scroll", "box-sizing:border-box", "text-overflow:ellipsis",
            "border:1px solid red", "outline:1px solid red",
        )
        unsupported.forEach { declaration ->
            assertTrue(declaration, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "$declaration;"),
            ) == null)
        }
    }

    @Test
    fun nativeCssProjectionAcceptsOnlyManualHyphenationDefault() {
        val css = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "hyphens:manual;"),
        )
        assertTrue(css != null && css.contains("hyphens:manual"))
        listOf("none", "auto", "inherit").forEach { value ->
            assertTrue(value, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "hyphens:$value;"),
            ) == null)
        }
    }

    @Test
    fun nativeCssProjectionAcceptsOnlyDirectionLtr() {
        val css = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "direction:ltr;"),
        )
        assertTrue(css != null && css.contains("direction:ltr"))
        listOf("rtl", "inherit", "auto").forEach { value ->
            assertTrue(value, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "direction:$value;"),
            ) == null)
        }
    }

    @Test
    fun nativeCssProjectionAcceptsOnlyHorizontalWritingMode() {
        val css = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "writing-mode: horizontal-tb;"),
        )
        assertTrue(css != null && css.contains("writing-mode:horizontal-tb"))
        listOf("vertical-rl", "vertical-lr", "sideways-rl", "sideways-lr", "inherit")
            .forEach { value ->
                assertTrue(value, ReaderCssDocument.renderNativeRules(
                    listOf(".reader-paragraph" to "writing-mode:$value;"),
                ) == null)
            }
    }

    @Test
    fun nativeCssProjectionAcceptsOnlyHorizontalTextOrientationMixed() {
        val css = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "writing-mode:horizontal-tb; text-orientation:mixed;"),
        )
        assertTrue(css != null && css.contains("text-orientation:mixed"))
        listOf("upright", "sideways", "use-glyph-orientation", "inherit").forEach { value ->
            assertTrue(value, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "text-orientation:$value;"),
            ) == null)
        }
    }

    @Test
    fun nativeCssProjectionAcceptsOnlyUnicodeBidiNormal() {
        val css = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "unicode-bidi:normal;"),
        )
        assertTrue(css != null && css.contains("unicode-bidi:normal"))
        listOf("embed", "bidi-override", "isolate", "isolate-override", "plaintext", "inherit")
            .forEach { value ->
                assertTrue(value, ReaderCssDocument.renderNativeRules(
                    listOf(".reader-paragraph" to "unicode-bidi:$value;"),
                ) == null)
            }
    }

    @Test
    fun nativeCssProjectionAcceptsOnlyAutomaticLastLineAlignment() {
        val css = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-align:justify; text-align-last:auto;"),
        )
        assertTrue(css != null && css.contains("text-align-last:auto"))
        listOf("start", "end", "left", "right", "center", "justify", "inherit").forEach { value ->
            assertTrue(value, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "text-align-last:$value;"),
            ) == null)
        }
    }

    @Test
    fun nativeCssProjectionAcceptsOnlyNoTextEmphasisMarks() {
        val css = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-emphasis-style:none;"),
        )
        assertTrue(css != null && css.contains("text-emphasis-style:none"))
        listOf("filled", "open", "dot", "circle", "sesame", "double-circle", "inherit")
            .forEach { value ->
                assertTrue(value, ReaderCssDocument.renderNativeRules(
                    listOf(".reader-paragraph" to "text-emphasis-style:$value;"),
                ) == null)
            }
    }

    @Test
    fun nativeCssProjectionAcceptsOnlyCanvasRubyAlignmentDefaults() {
        val css = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "ruby-position:over; ruby-align:center;"),
        )
        assertTrue(css != null && css.contains("ruby-position:over") && css.contains("ruby-align:center"))
        listOf("under", "inter-character", "inherit").forEach { value ->
            assertTrue(value, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "ruby-position:$value;"),
            ) == null)
        }
        listOf("start", "space-around", "space-between", "inherit").forEach { value ->
            assertTrue(value, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "ruby-align:$value;"),
            ) == null)
        }
    }

    @Test
    fun nativeCssProjectionAcceptsOnlyDefaultBackgroundClip() {
        val css = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "background-clip:border-box;"),
        )
        assertTrue(css != null && css.contains("background-clip:border-box"))
        listOf("padding-box", "content-box", "text", "inherit").forEach { value ->
            assertTrue(value, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "background-clip:$value;"),
            ) == null)
        }
    }

    @Test
    fun nativeCssProjectionAcceptsOnlyNoBackgroundImageLayer() {
        val css = ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "background-image:none;"),
        )
        assertTrue(css != null && css.contains("background-image:none"))
        listOf("url(cover.png)", "linear-gradient(red, blue)", "inherit").forEach { value ->
            assertTrue(value, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "background-image:$value;"),
            ) == null)
        }
    }

    @Test
    fun nativeCssProjectionAcceptsOnlyBackgroundLayerDefaultsWithoutAnImage() {
        val defaults = listOf(
            "background-image:none", "background-repeat:repeat",
            "background-position:0% 0%", "background-size:auto",
            "background-attachment:scroll", "background-origin:padding-box",
        )
        defaults.forEach { declaration ->
            assertTrue(declaration, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "$declaration;"),
            ) != null)
        }
        val unsupported = listOf(
            "background-image:url(cover.png)", "background-image:linear-gradient(red, blue)",
            "background-repeat:no-repeat", "background-repeat:space",
            "background-position:center", "background-position:10px 20px",
            "background-size:cover", "background-size:contain",
            "background-attachment:fixed", "background-attachment:local",
            "background-origin:border-box", "background-origin:content-box",
        )
        unsupported.forEach { declaration ->
            assertTrue(declaration, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "$declaration;"),
            ) == null)
        }
    }

    @Test
    fun nativeCssProjectionAcceptsBoundedOneToFourValueMarginPaddingAndRightInsets() {
        val safe = listOf(
            "margin:0", "margin:0px", "margin:0pt", "margin:0%", "margin:4px",
            "margin:4px 8pt", "margin:1px 2px 3pt 4pt", "margin:0% 4px", "margin-right:2px",
            "padding:0", "padding:0px", "padding:0pt", "padding:0%", "padding:2px",
            "padding:2pt 3px", "padding:1px 2px 3pt 4pt", "padding:1px 2px 3px", "padding-right:1px",
        )
        safe.forEach { declaration ->
            assertTrue(declaration, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "$declaration;"),
            ) != null)
        }
        listOf(
            "margin:4px 2%", "padding:3px 2% 1px", "margin:1px 2px 3px 4px 5px",
            "padding:-1px 2px", "margin:1em", "padding:2",
        ).forEach { declaration ->
            assertTrue(declaration, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "$declaration;"),
            ) == null)
        }
    }

    @Test
    fun nativeCssProjectionAcceptsOnlyNoShadowAndZeroBorderDefaults() {
        listOf(
            "box-shadow:none", "border-radius:0", "border-radius:0px",
            "border-radius:0pt", "border-radius:0%", "border-width:0", "border-width:0px",
        ).forEach { declaration ->
            assertTrue(declaration, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "$declaration;"),
            ) != null)
        }
        listOf(
            "box-shadow:0 2px 4px #000", "border-radius:4px",
            "border-radius:0 4px", "border-width:1px", "border-width:0%",
        ).forEach { declaration ->
            assertTrue(declaration, ReaderCssDocument.renderNativeRules(
                listOf(".reader-paragraph" to "$declaration;"),
            ) == null)
        }
    }


}
