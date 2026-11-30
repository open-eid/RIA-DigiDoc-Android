// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName", "FunctionName")

package ee.ria.DigiDoc.ui.component.shared

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import ee.ria.DigiDoc.R

@Composable
fun HrefDynamicText(
    modifier: Modifier,
    text1: String?,
    text2: String?,
    linkText: String,
    linkUrl: String,
    newLineBeforeLink: Boolean = false,
    newLineBeforeText2: Boolean = false,
    textStyle: TextStyle =
        TextStyle(
            textAlign = TextAlign.Start,
        ),
) {
    val linkStyles = linkStyles(MaterialTheme.colorScheme.onSecondaryContainer)
    val linkDescription = stringResource(R.string.link)
    val annotatedStringWithLinks =
        createAnnotatedStringWithLinks(
            text1,
            text2,
            linkText,
            linkUrl,
            linkStyles,
            newLineBeforeLink,
            newLineBeforeText2,
        )

    val windowInfo = LocalWindowInfo.current
    val containerHeight = with(LocalDensity.current) { windowInfo.containerSize.height.toDp() }

    BasicText(
        modifier =
            modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .heightIn(max = containerHeight / 2)
                .verticalScroll(rememberScrollState())
                .semantics {
                    if (linkUrl.isNotEmpty()) {
                        val text = annotatedStringWithLinks.text
                        val spokenUrl = linkUrl.substringAfter("://").removeSuffix("/")
                        contentDescription =
                            if (text.contains(spokenUrl)) {
                                "$text, $linkDescription"
                            } else {
                                "$text, $spokenUrl, $linkDescription"
                            }
                    }
                }.testTag("hrefDynamicText"),
        text = annotatedStringWithLinks,
        style = textStyle,
    )
}

fun createAnnotatedStringWithLinks(
    text1: String?,
    text2: String?,
    linkText: String,
    linkUrl: String,
    linkStyles: TextLinkStyles,
    newLineBeforeLink: Boolean = false,
    newLineBeforeText2: Boolean = false,
): AnnotatedString =
    buildAnnotatedString {
        text1?.let(::append)

        if (newLineBeforeLink) {
            appendLine()
        } else if (!text1.isNullOrBlank()) {
            append(" ")
        }

        if (linkUrl.isNotEmpty()) {
            withLink(LinkAnnotation.Url(url = linkUrl, styles = linkStyles)) {
                append(linkText)
            }
        } else {
            withStyle(linkStyles.style ?: SpanStyle()) {
                append(linkText)
            }
        }

        text2?.let {
            if (newLineBeforeText2) {
                appendLine()
            } else if (it.firstOrNull()?.isLetterOrDigit() == true) {
                append(" ")
            }
            append(it)
        }
    }
